import { Match, Template } from 'aws-cdk-lib/assertions';
import { WebStack } from '../lib/web/web-stack';
import { createTestApp, testEnv } from './workops-test-fixtures';

describe('WorkOps WebStack', () => {
  const app = createTestApp('dev');
  const stack = new WebStack(app, 'WebStack', { env: testEnv });
  const template = Template.fromStack(stack);
  const templateText = JSON.stringify(template.toJSON());

  test('runs the web image asset on ARM64 with the dev profile in its own cluster', () => {
    template.hasResourceProperties('AWS::ECS::Cluster', { ClusterName: 'workops-dev-cluster' });
    template.hasResourceProperties('AWS::ECS::TaskDefinition', {
      RuntimePlatform: { CpuArchitecture: 'ARM64', OperatingSystemFamily: 'LINUX' },
      ContainerDefinitions: [
        Match.objectLike({
          Name: 'web',
          Image: Match.objectLike({ 'Fn::Sub': Match.stringLikeRegexp(stack.webImage.assetHash) }),
          Environment: Match.arrayWith([{ Name: 'SPRING_PROFILES_ACTIVE', Value: 'dev' }]),
        }),
      ],
    });
  });

  test('connects to RDS without a password, only as web_app', () => {
    expect(templateText).not.toContain('WORKOPS_DB_PASSWORD');
    template.hasResourceProperties('AWS::IAM::Policy', {
      PolicyDocument: {
        Statement: Match.arrayWith([
          Match.objectLike({
            Action: 'rds-db:connect',
            Resource: Match.objectLike({
              'Fn::Join': Match.arrayWith([Match.arrayWith(['/web_app'])]),
            }),
          }),
        ]),
      },
    });
  });

  test('rolls back failed rolling deployments with the circuit breaker', () => {
    template.hasResourceProperties('AWS::ECS::Service', {
      DeploymentConfiguration: Match.objectLike({
        DeploymentCircuitBreaker: { Enable: true, Rollback: true },
      }),
    });
  });

  test('lets the ALB reach web tasks on 8080 and web tasks reach the DB on 3306', () => {
    template.hasResourceProperties('AWS::EC2::SecurityGroupIngress', {
      FromPort: 8080,
      GroupId: Match.objectLike({ 'Fn::GetAtt': Match.arrayWith(['GroupId']) }),
    });
    template.hasResourceProperties('AWS::EC2::SecurityGroupIngress', {
      FromPort: 3306,
      GroupId: { Ref: Match.stringLikeRegexp('dbsecuritygroupid') },
    });
  });

  test('keeps web logs for seven days', () => {
    template.hasResourceProperties('AWS::Logs::LogGroup', {
      LogGroupName: '/workops/dev/web',
      RetentionInDays: 7,
    });
  });
});
