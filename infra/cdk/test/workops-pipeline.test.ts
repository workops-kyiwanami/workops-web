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
  const templateText = JSON.stringify(template.toJSON());

  test('reads workops-web and workops-db from the dev branch', () => {
    template.resourceCountIs('AWS::CodeStarConnections::Connection', 0);
    template.hasResourceProperties('AWS::CodePipeline::Pipeline', {
      Name: 'workops-dev-web-pipeline',
      PipelineType: 'V2',
      Stages: Match.arrayWith([
        Match.objectLike({
          Name: 'Source',
          Actions: [
            Match.objectLike({
              Configuration: Match.objectLike({
                BranchName: stage,
                FullRepositoryId: testGitHubRepository,
              }),
            }),
            Match.objectLike({
              Configuration: Match.objectLike({
                BranchName: stage,
                DetectChanges: true,
                FullRepositoryId: 'owner/workops-db',
              }),
            }),
          ],
        }),
      ]),
    });
  });

  test('runs Gitleaks and mvn verify in synth', () => {
    template.hasResourceProperties('AWS::CodeBuild::Project', {
      Source: Match.objectLike({
        BuildSpec: Match.stringLikeRegexp(
          'gitleaks:v8.30.1 dir /repo[\\s\\S]*mvnw -B verify[\\s\\S]*npm run test[\\s\\S]*npm run lint[\\s\\S]*npx cdk synth',
        ),
      }),
    });
    expect(templateText).not.toContain('spotless');
    expect(templateText).not.toContain('codeartifact');
  });

  test('scans the web image with Trivy before deploying WebStack', () => {
    template.hasResourceProperties('AWS::CodeBuild::Project', {
      Source: Match.objectLike({
        BuildSpec: Match.stringLikeRegexp('--severity HIGH,CRITICAL'),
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
    expect(templateText).not.toContain('ManualApproval');
  });

  test('notifies pipeline failures by email without creating the service-linked role', () => {
    template.resourceCountIs('AWS::IAM::ServiceLinkedRole', 0);
    template.hasResourceProperties('AWS::CodeStarNotifications::NotificationRule', {
      EventTypeIds: ['codepipeline-pipeline-pipeline-execution-failed'],
    });
  });
});
