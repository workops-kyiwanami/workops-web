import { Duration, RemovalPolicy, Stack, StackProps } from 'aws-cdk-lib';
import { BuildSpec } from 'aws-cdk-lib/aws-codebuild';
import { DetailType } from 'aws-cdk-lib/aws-codestarnotifications';
import {
  Artifact,
  PipelineNotificationEvents,
  PipelineType,
  Pipeline as CodePipelinePipeline,
} from 'aws-cdk-lib/aws-codepipeline';
import { CodeStarConnectionsSourceAction } from 'aws-cdk-lib/aws-codepipeline-actions';
import { Effect, PolicyStatement } from 'aws-cdk-lib/aws-iam';
import { Bucket, BucketEncryption } from 'aws-cdk-lib/aws-s3';
import { Topic } from 'aws-cdk-lib/aws-sns';
import { EmailSubscription } from 'aws-cdk-lib/aws-sns-subscriptions';
import { CodeBuildStep, CodePipeline, CodePipelineFileSet } from 'aws-cdk-lib/pipelines';
import { Construct } from 'constructs';
import { stackName } from '../shared/environment';
import { createBuildEnvironment, gitleaksCommand, trivyCommands } from './pipeline-build-steps';
import { WebStage } from './pipeline-deploy-stages';

export interface PipelineStackProps extends StackProps {
  stage: string;
  githubRepository: string;
  notificationEmail: string;
  codeConnectionArn: string;
}

interface GitHubRepositoryName {
  owner: string;
  repo: string;
}

export class PipelineStack extends Stack {
  constructor(scope: Construct, id: string, props: PipelineStackProps) {
    super(scope, id, {
      ...props,
      stackName: stackName(scope, 'web-pipeline'),
    });

    const buildEnvironment = createBuildEnvironment();
    // The CodeStar Notifications service-linked role is created by the workops-platform pipeline.
    const artifactBucket = new Bucket(this, 'ArtifactBucket', {
      bucketName: `workops-${props.stage}-web-pipeline-artifacts`,
      encryption: BucketEncryption.S3_MANAGED,
      lifecycleRules: [
        {
          expiration: Duration.days(30),
          noncurrentVersionExpiration: Duration.days(1),
        },
      ],
      removalPolicy: RemovalPolicy.DESTROY,
      versioned: true,
    });
    const notificationTopic = new Topic(this, 'PipelineNotificationTopic', {
      topicName: `workops-${props.stage}-web-pipeline-notifications`,
    });
    notificationTopic.addSubscription(new EmailSubscription(props.notificationEmail));

    const githubRepositoryName = this.parseGitHubRepository(props.githubRepository);
    const sourceArtifact = new Artifact('SourceArtifact');
    const sourceAction = new CodeStarConnectionsSourceAction({
      actionName: 'GitHubSource',
      branch: props.stage,
      connectionArn: props.codeConnectionArn,
      output: sourceArtifact,
      owner: githubRepositoryName.owner,
      repo: githubRepositoryName.repo,
      triggerOnPush: true,
    });
    // Web tests read the workops-db SQL, so a workops-db push also starts this pipeline.
    const dbSourceArtifact = new Artifact('DbSourceArtifact');
    const dbSourceAction = new CodeStarConnectionsSourceAction({
      actionName: 'WorkopsDbSource',
      branch: props.stage,
      connectionArn: props.codeConnectionArn,
      output: dbSourceArtifact,
      owner: githubRepositoryName.owner,
      repo: 'workops-db',
      triggerOnPush: true,
    });

    const codePipeline = new CodePipelinePipeline(this, 'Pipeline', {
      artifactBucket,
      crossAccountKeys: false,
      pipelineName: `workops-${props.stage}-web-pipeline`,
      pipelineType: PipelineType.V2,
      usePipelineRoleForActions: true,
    });
    codePipeline.addStage({
      actions: [sourceAction, dbSourceAction],
      stageName: 'Source',
    });
    const source = CodePipelineFileSet.fromArtifact(sourceArtifact);

    const pipeline = new CodePipeline(this, 'CdkPipeline', {
      codeBuildDefaults: {
        buildEnvironment,
      },
      codePipeline,
      dockerEnabledForSynth: true,
      pipelineType: PipelineType.V2,
      selfMutation: true,
      synth: new CodeBuildStep('Synth', {
        buildEnvironment,
        additionalInputs: {
          '../workops-db': CodePipelineFileSet.fromArtifact(dbSourceArtifact),
        },
        commands: [
          gitleaksCommand(),
          'cd apps/web',
          './mvnw -B verify',
          'cd ../../infra/cdk',
          'npm ci',
          'npm run build',
          'npm run test',
          'npm run lint',
          'npx cdk synth',
        ],
        env: {
          TESTCONTAINERS_RYUK_DISABLED: 'true',
          GITHUB_REPOSITORY: props.githubRepository,
          WORKOPS_CODECONNECTION_ARN: props.codeConnectionArn,
          WORKOPS_OPS_NOTIFICATION_EMAIL: props.notificationEmail,
          WORKOPS_SOURCE_BRANCH: props.stage,
        },
        input: source,
        partialBuildSpec: BuildSpec.fromObject({
          phases: {
            install: {
              'runtime-versions': {
                java: 'corretto25',
                nodejs: 24,
              },
            },
          },
          version: '0.2',
        }),
        primaryOutputDirectory: 'infra/cdk/cdk.out',
        rolePolicyStatements: [
          new PolicyStatement({
            actions: ['ec2:DescribeAvailabilityZones'],
            effect: Effect.ALLOW,
            resources: ['*'],
          }),
          new PolicyStatement({
            actions: ['cloudformation:ListResources'],
            effect: Effect.ALLOW,
            resources: ['*'],
          }),
        ],
      }),
      usePipelineRoleForActions: true,
    });

    pipeline.addStage(new WebStage(this, 'DeployWeb'), {
      pre: [
        new CodeBuildStep('Trivy', {
          buildEnvironment,
          commands: trivyCommands(),
          input: source,
        }),
      ],
    });
    pipeline.buildPipeline();

    codePipeline.notifyOn('PipelineNotifications', notificationTopic, {
      detailType: DetailType.BASIC,
      events: [PipelineNotificationEvents.PIPELINE_EXECUTION_FAILED],
    });
  }

  private parseGitHubRepository(githubRepository: string): GitHubRepositoryName {
    const parts = githubRepository.split('/');
    const owner = parts[0];
    const repo = parts[1];

    if (parts.length !== 2 || !owner || !repo) {
      throw new Error('githubRepository must use owner/repo format');
    }

    return {
      owner,
      repo,
    };
  }
}
