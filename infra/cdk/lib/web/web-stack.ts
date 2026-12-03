import * as path from 'node:path';
import { ArnFormat, Duration, RemovalPolicy, Stack, StackProps } from 'aws-cdk-lib';
import { CfnSecurityGroupIngress, Port, SecurityGroup } from 'aws-cdk-lib/aws-ec2';
import { Platform } from 'aws-cdk-lib/aws-ecr-assets';
import {
  Cluster,
  ContainerImage,
  CpuArchitecture,
  FargateService,
  FargateTaskDefinition,
  LogDrivers,
  OperatingSystemFamily,
} from 'aws-cdk-lib/aws-ecs';
import {
  ApplicationListener,
  ApplicationListenerRule,
  ApplicationProtocol,
  ApplicationTargetGroup,
  ListenerAction,
  ListenerCondition,
  TargetType,
} from 'aws-cdk-lib/aws-elasticloadbalancingv2';
import { PolicyStatement } from 'aws-cdk-lib/aws-iam';
import { LogGroup, RetentionDays } from 'aws-cdk-lib/aws-logs';
import { Construct } from 'constructs';
import { contractValue, foundationNetwork, identityContract } from '../shared/contract-imports';
import { readStage, stackName, stagePath } from '../shared/environment';

const WEB_APP_DIRECTORY = path.join(__dirname, '..', '..', '..', '..', 'apps', 'web');
const DB_APP_USER = 'web_app';

export class WebStack extends Stack {
  public readonly service: FargateService;

  constructor(scope: Construct, id: string, props: StackProps) {
    const stage = readStage(scope);
    super(scope, id, {
      ...props,
      stackName: stackName(scope, 'web'),
    });

    const network = foundationNetwork(this);
    const identity = identityContract(this);
    const cloudFrontHttpsUrl = contractValue(this, 'web-delivery/cloudfront-https-url');
    const dbInstanceResourceId = contractValue(this, 'db/instance-resource-id');
    const albSecurityGroup = SecurityGroup.fromSecurityGroupId(
      this,
      'AlbSecurityGroup',
      contractValue(this, 'foundation/security-groups/alb-sg-id'),
    );

    // The web stack owns the rules for traffic it needs: ALB to web, and web to DB.
    const webSecurityGroup = new SecurityGroup(this, 'WebSecurityGroup', {
      description: 'WorkOps web tasks security group',
      securityGroupName: `workops-${stage}-web-sg`,
      vpc: network.vpc,
    });
    webSecurityGroup.addIngressRule(
      albSecurityGroup,
      Port.tcp(8080),
      'Allow WorkOps ALB to reach web tasks',
    );
    new CfnSecurityGroupIngress(this, 'DbIngressFromWeb', {
      groupId: contractValue(this, 'foundation/security-groups/db-sg-id'),
      ipProtocol: 'tcp',
      sourceSecurityGroupId: webSecurityGroup.securityGroupId,
      fromPort: 3306,
      toPort: 3306,
      description: 'Allow WorkOps web tasks to reach MySQL',
    });

    const webLogGroup = new LogGroup(this, 'WebLogGroup', {
      logGroupName: stagePath(this, 'web'),
      removalPolicy: RemovalPolicy.DESTROY,
      retention: RetentionDays.ONE_WEEK,
    });

    const taskDefinition = new FargateTaskDefinition(this, 'WebTaskDefinition', {
      family: `workops-${stage}-web`,
      cpu: 512,
      memoryLimitMiB: 1024,
      runtimePlatform: {
        operatingSystemFamily: OperatingSystemFamily.LINUX,
        cpuArchitecture: CpuArchitecture.ARM64,
      },
    });
    // WorkOps user creation can create Cognito users, but cannot read, update, disable, or delete them.
    taskDefinition.addToTaskRolePolicy(
      new PolicyStatement({
        actions: ['cognito-idp:AdminCreateUser'],
        resources: [
          this.formatArn({
            service: 'cognito-idp',
            resource: 'userpool',
            resourceName: identity.userPoolId,
            arnFormat: ArnFormat.SLASH_RESOURCE_NAME,
          }),
        ],
      }),
    );
    // IAM DB authentication lets the task connect only as the web_app database user.
    taskDefinition.addToTaskRolePolicy(
      new PolicyStatement({
        actions: ['rds-db:connect'],
        resources: [
          this.formatArn({
            service: 'rds-db',
            resource: 'dbuser',
            resourceName: `${dbInstanceResourceId}/${DB_APP_USER}`,
            arnFormat: ArnFormat.COLON_RESOURCE_NAME,
          }),
        ],
      }),
    );

    taskDefinition.addContainer('WebContainer', {
      containerName: 'web',
      image: ContainerImage.fromAsset(WEB_APP_DIRECTORY, {
        platform: Platform.LINUX_ARM64,
      }),
      environment: {
        AWS_REGION: Stack.of(this).region,
        SPRING_PROFILES_ACTIVE: 'dev',
        WORKOPS_DB_ENDPOINT_ADDRESS: contractValue(this, 'db/endpoint-address'),
        WORKOPS_DB_PORT: contractValue(this, 'db/port'),
        WORKOPS_DB_NAME: contractValue(this, 'db/name'),
        WORKOPS_COGNITO_USER_POOL_ID: identity.userPoolId,
        WORKOPS_COGNITO_PLATFORM_CLIENT_ID: identity.platformClientId,
        WORKOPS_COGNITO_TENANT_CLIENT_ID: identity.tenantClientId,
        WORKOPS_COGNITO_HOSTED_UI_DOMAIN_BASE_URL: identity.hostedUiDomainBaseUrl,
        WORKOPS_COGNITO_LOGOUT_URI: `${cloudFrontHttpsUrl}/login`,
        WORKOPS_COGNITO_PLATFORM_REDIRECT_URI: `${cloudFrontHttpsUrl}/login/oauth2/code/platform`,
        WORKOPS_COGNITO_TENANT_REDIRECT_URI: `${cloudFrontHttpsUrl}/login/oauth2/code/tenant`,
      },
      logging: LogDrivers.awsLogs({
        logGroup: webLogGroup,
        streamPrefix: 'web',
      }),
      portMappings: [
        {
          containerPort: 8080,
        },
      ],
    });

    const targetGroup = new ApplicationTargetGroup(this, 'WebTargetGroup', {
      vpc: network.vpc,
      targetType: TargetType.IP,
      protocol: ApplicationProtocol.HTTP,
      port: 8080,
      targetGroupName: `workops-${stage}-web-tg`,
      healthCheck: {
        path: '/actuator/health',
        healthyHttpCodes: '200',
        interval: Duration.seconds(30),
        timeout: Duration.seconds(5),
        healthyThresholdCount: 2,
        unhealthyThresholdCount: 3,
      },
    });
    targetGroup.setAttribute('deregistration_delay.timeout_seconds', '30');
    const listenerRule = new ApplicationListenerRule(this, 'WebListenerRule', {
      listener: ApplicationListener.fromApplicationListenerAttributes(this, 'WebHttpListener', {
        defaultPort: 80,
        listenerArn: contractValue(this, 'web-ingress/listener/http-listener-arn'),
        securityGroup: albSecurityGroup,
      }),
      priority: 10,
      conditions: [ListenerCondition.pathPatterns(['/*'])],
      action: ListenerAction.forward([targetGroup]),
    });

    // Rolling updates roll back automatically through the deployment circuit breaker.
    this.service = new FargateService(this, 'WebService', {
      cluster: Cluster.fromClusterAttributes(this, 'EcsCluster', {
        clusterArn: contractValue(this, 'foundation/ecs/cluster-arn'),
        clusterName: contractValue(this, 'foundation/ecs/cluster-name'),
        vpc: network.vpc,
      }),
      serviceName: `workops-${stage}-web`,
      taskDefinition,
      desiredCount: 1,
      assignPublicIp: false,
      circuitBreaker: {
        rollback: true,
      },
      healthCheckGracePeriod: Duration.seconds(90),
      minHealthyPercent: 100,
      maxHealthyPercent: 200,
      securityGroups: [webSecurityGroup],
      vpcSubnets: {
        subnets: network.appSubnets,
      },
    });
    this.service.attachToApplicationTargetGroup(targetGroup);
    this.service.node.addDependency(listenerRule);
  }
}
