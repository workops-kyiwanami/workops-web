import { Match, Template } from 'aws-cdk-lib/assertions';
import { WebStack } from '../lib/web/web-stack';
import { createTestApp, testEnv } from './workops-test-fixtures';

describe('WorkOps WebStack', () => {
  const app = createTestApp('dev');
  const stack = new WebStack(app, 'WebStack', { env: testEnv });
  const template = Template.fromStack(stack);
  const templateText = JSON.stringify(template.toJSON());

  test('runs the web image built from a container asset on ARM64 with the dev profile', () => {
    template.hasResourceProperties('AWS::ECS::TaskDefinition', {
      RuntimePlatform: { CpuArchitecture: 'ARM64', OperatingSystemFamily: 'LINUX' },
      ContainerDefinitions: [
        Match.objectLike({
          Name: 'web',
          Image: Match.objectLike({ 'Fn::Sub': Match.stringLikeRegexp('container-assets') }),
          Environment: Match.arrayWith([{ Name: 'SPRING_PROFILES_ACTIVE', Value: 'dev' }]),
        }),
      ],
    });
    template.resourceCountIs('AWS::ECR::Repository', 0);
    expect(templateText).not.toContain('WORKOPS_DB_PASSWORD');
  });

  test('updates with rolling deployments and the circuit breaker instead of Blue/Green', () => {
    template.hasResourceProperties('AWS::ECS::Service', {
      DeploymentConfiguration: Match.objectLike({
        DeploymentCircuitBreaker: { Enable: true, Rollback: true },
      }),
    });
    template.resourceCountIs('AWS::ElasticLoadBalancingV2::TargetGroup', 1);
    template.resourceCountIs('AWS::CloudWatch::Alarm', 0);
    expect(templateText).not.toContain('BLUE_GREEN');
  });

  test('owns the web security group rules from the ALB and to the DB', () => {
    template.hasResourceProperties('AWS::EC2::SecurityGroup', { GroupName: 'workops-dev-web-sg' });
    template.hasResourceProperties('AWS::EC2::SecurityGroupIngress', {
      Description: 'Allow WorkOps ALB to reach web tasks',
      FromPort: 8080,
    });
    template.hasResourceProperties('AWS::EC2::SecurityGroupIngress', {
      Description: 'Allow WorkOps web tasks to reach MySQL',
      FromPort: 3306,
    });
  });

  test('lets the task connect to RDS only as web_app', () => {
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

  test('keeps web logs for seven days', () => {
    template.hasResourceProperties('AWS::Logs::LogGroup', {
      LogGroupName: '/workops/dev/web',
      RetentionInDays: 7,
    });
    template.resourceCountIs('AWS::Logs::MetricFilter', 0);
  });
});
