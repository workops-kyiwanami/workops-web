import { DefaultStackSynthesizer, Duration, RemovalPolicy, Stack, StackProps } from 'aws-cdk-lib';
import { BuildSpec } from 'aws-cdk-lib/aws-codebuild';
import { DetailType } from 'aws-cdk-lib/aws-codestarnotifications';
import { PipelineNotificationEvents } from 'aws-cdk-lib/aws-codepipeline';
import { Effect, PolicyStatement } from 'aws-cdk-lib/aws-iam';
import { LogGroup, RetentionDays } from 'aws-cdk-lib/aws-logs';
import { Bucket, BucketEncryption } from 'aws-cdk-lib/aws-s3';
import { Topic } from 'aws-cdk-lib/aws-sns';
import { EmailSubscription } from 'aws-cdk-lib/aws-sns-subscriptions';
import { CodeBuildStep, CodePipeline, CodePipelineSource } from 'aws-cdk-lib/pipelines';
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

export class PipelineStack extends Stack {
  constructor(scope: Construct, id: string, props: PipelineStackProps) {
    super(scope, id, {
      ...props,
      stackName: stackName(scope, 'web-pipeline'),
    });

    const artifactBucket = new Bucket(this, 'ArtifactBucket', {
      autoDeleteObjects: true,
      encryption: BucketEncryption.S3_MANAGED,
      lifecycleRules: [{ expiration: Duration.days(30) }],
      removalPolicy: RemovalPolicy.DESTROY,
    });
    const logGroup = new LogGroup(this, 'PipelineLogGroup', {
      removalPolicy: RemovalPolicy.DESTROY,
      retention: RetentionDays.ONE_WEEK,
    });
    const notificationTopic = new Topic(this, 'PipelineNotificationTopic', {
      topicName: `workops-${props.stage}-web-pipeline-notifications`,
    });
    notificationTopic.addSubscription(new EmailSubscription(props.notificationEmail));

    const source = CodePipelineSource.connection(props.githubRepository, props.stage, {
      connectionArn: props.codeConnectionArn,
      triggerOnPush: true,
    });
    // Web tests read the workops-db SQL, so a workops-db push also starts this pipeline.
    const owner = props.githubRepository.split('/')[0];
    const dbSource = CodePipelineSource.connection(`${owner}/workops-db`, props.stage, {
      connectionArn: props.codeConnectionArn,
      triggerOnPush: true,
    });

    const pipeline = new CodePipeline(this, 'CdkPipeline', {
      artifactBucket,
      codeBuildDefaults: {
        buildEnvironment: createBuildEnvironment(),
        logging: { cloudWatch: { logGroup } },
      },
      pipelineName: `workops-${props.stage}-web-pipeline`,
      selfMutation: true,
      synth: new CodeBuildStep('Synth', {
        additionalInputs: {
          '../workops-db': dbSource,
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
      }),
    });

    const webStage = new WebStage(this, 'DeployWeb');
    const assetRepositoryName = `cdk-${DefaultStackSynthesizer.DEFAULT_QUALIFIER}-container-assets-${this.account}-${this.region}`;
    pipeline.addStage(webStage, {
      pre: [
        new CodeBuildStep('Trivy', {
          commands: trivyCommands(),
          env: {
            IMAGE_URI: `${this.account}.dkr.ecr.${this.region}.amazonaws.com/${assetRepositoryName}:${webStage.webStack.webImage.assetHash}`,
          },
          rolePolicyStatements: [
            new PolicyStatement({
              actions: ['ecr:GetAuthorizationToken'],
              effect: Effect.ALLOW,
              resources: ['*'],
            }),
            new PolicyStatement({
              actions: ['ecr:BatchCheckLayerAvailability', 'ecr:BatchGetImage', 'ecr:GetDownloadUrlForLayer'],
              effect: Effect.ALLOW,
              resources: [`arn:${this.partition}:ecr:${this.region}:${this.account}:repository/${assetRepositoryName}`],
            }),
          ],
        }),
        new CodeBuildStep('TrivyApi', {
          commands: trivyCommands(),
          env: {
            IMAGE_URI: `${this.account}.dkr.ecr.${this.region}.amazonaws.com/${assetRepositoryName}:${webStage.webStack.apiImage.assetHash}`,
          },
          rolePolicyStatements: [
            new PolicyStatement({
              actions: ['ecr:GetAuthorizationToken'],
              effect: Effect.ALLOW,
              resources: ['*'],
            }),
            new PolicyStatement({
              actions: ['ecr:BatchCheckLayerAvailability', 'ecr:BatchGetImage', 'ecr:GetDownloadUrlForLayer'],
              effect: Effect.ALLOW,
              resources: [`arn:${this.partition}:ecr:${this.region}:${this.account}:repository/${assetRepositoryName}`],
            }),
          ],
        }),
      ],
    });
    pipeline.buildPipeline();

    pipeline.pipeline.notifyOn('PipelineNotifications', notificationTopic, {
      detailType: DetailType.BASIC,
      events: [PipelineNotificationEvents.PIPELINE_EXECUTION_FAILED],
      // Notification rule names are unique per account, so each repository names its own rule.
      notificationRuleName: `workops-${props.stage}-web-pipeline-failed`,
    });
  }
}
