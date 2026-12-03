import { Match, Template } from 'aws-cdk-lib/assertions';
import { PipelineStack } from '../lib/pipeline/pipeline-stack';
import {
  createTestApp,
  testCodeConnectionArn,
  testEnv,
  testGitHubRepository,
  testOpsNotificationEmail,
} from './workops-test-fixtures';

describe('WorkOps web pipeline', () => {
  const stage = 'dev';
  const app = createTestApp(stage);
  const pipelineStack = new PipelineStack(app, 'PipelineStack', {
    env: testEnv,
    codeConnectionArn: testCodeConnectionArn,
    githubRepository: testGitHubRepository,
    notificationEmail: testOpsNotificationEmail,
    stage,
  });
  const template = Template.fromStack(pipelineStack);

  test('starts on pushes to workops-web and workops-db', () => {
    template.hasResourceProperties('AWS::CodePipeline::Pipeline', {
      Name: 'workops-dev-web-pipeline',
      Stages: Match.arrayWith([
        Match.objectLike({
          Name: 'Source',
          Actions: Match.arrayWith([
            Match.objectLike({
              Configuration: Match.objectLike({ BranchName: stage, FullRepositoryId: testGitHubRepository }),
            }),
            Match.objectLike({
              Configuration: Match.objectLike({ BranchName: stage, FullRepositoryId: 'owner/workops-db' }),
            }),
          ]),
        }),
      ]),
    });
  });

  test('runs Gitleaks and mvn verify in synth', () => {
    template.hasResourceProperties('AWS::CodeBuild::Project', {
      Source: Match.objectLike({ BuildSpec: Match.stringLikeRegexp('gitleaks:v8.30.1 dir /repo') }),
    });
    template.hasResourceProperties('AWS::CodeBuild::Project', {
      Source: Match.objectLike({ BuildSpec: Match.stringLikeRegexp('mvnw -B verify') }),
    });
  });

  test('scans the pushed web image with Trivy before deploying WebStack', () => {
    template.hasResourceProperties('AWS::CodeBuild::Project', {
      Source: Match.objectLike({
        BuildSpec: Match.stringLikeRegexp('trivy:0.71.2 image --exit-code 1 --severity HIGH,CRITICAL'),
      }),
    });
    template.hasResourceProperties('AWS::CodePipeline::Pipeline', {
      Stages: Match.arrayWith([
        Match.objectLike({
          Name: 'DeployWeb',
          Actions: Match.arrayWith([
            Match.objectLike({ Name: 'Trivy', RunOrder: 1 }),
            Match.objectLike({ Name: Match.stringLikeRegexp('workops-dev-web.Deploy') }),
          ]),
        }),
      ]),
    });
  });

  test('notifies pipeline failures by email', () => {
    template.hasResourceProperties('AWS::CodeStarNotifications::NotificationRule', {
      Name: 'workops-dev-web-pipeline-failed',
      EventTypeIds: ['codepipeline-pipeline-pipeline-execution-failed'],
    });
  });
});
