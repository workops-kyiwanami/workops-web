import * as path from 'node:path';
import { ArnFormat, Duration, RemovalPolicy, Stack, StackProps } from 'aws-cdk-lib';
import { CfnSecurityGroupIngress, Port, SecurityGroup } from 'aws-cdk-lib/aws-ec2';
import { DockerImageAsset, Platform } from 'aws-cdk-lib/aws-ecr-assets';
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
  // The pipeline scans this exact image with Trivy before deploying the stack.
  public readonly webImage: DockerImageAsset;
  public readonly apiService: FargateService;
  public readonly apiImage: DockerImageAsset;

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
    // The purchase app's Terraform owns the approval queue and publishes it through SSM.
    const purchaseApprovalQueueUrl = contractValue(this, 'purchase/approval-queue-url');
    const purchaseApprovalQueueArn = contractValue(this, 'purchase/approval-queue-arn');
    // The header links to the purchase web app, whose URL the purchase app's Terraform publishes.
    const purchaseWebUrl = contractValue(this, 'purchase/web-url');
    const albSecurityGroup = SecurityGroup.fromSecurityGroupId(
      this,
      'AlbSecurityGroup',
      contractValue(this, 'foundation/security-groups/alb-sg-id'),
    );

    // The web stack owns the rules for traffic it needs: ALB to web and api, and both to DB.
    const webSecurityGroup = new SecurityGroup(this, 'WebSecurityGroup', {
      description: 'WorkOps web and api tasks security group',
      securityGroupName: `workops-${stage}-web-sg`,
      vpc: network.vpc,
    });
    webSecurityGroup.addIngressRule(
      albSecurityGroup,
      Port.tcp(8080),
      'Allow WorkOps ALB to reach web tasks',
    );
    new CfnSecurityGroupIngress(this, 'DbIngressFromWeb', {
      groupId: contractValue(this, 'db/security-group-id'),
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

    this.webImage = new DockerImageAsset(this, 'WebImage', {
      directory: WEB_APP_DIRECTORY,
      platform: Platform.LINUX_ARM64,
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
    const dbConnectStatement = new PolicyStatement({
      actions: ['rds-db:connect'],
      resources: [
        this.formatArn({
          service: 'rds-db',
          resource: 'dbuser',
          resourceName: `${dbInstanceResourceId}/${DB_APP_USER}`,
          arnFormat: ArnFormat.COLON_RESOURCE_NAME,
        }),
      ],
    });
    taskDefinition.addToTaskRolePolicy(dbConnectStatement);
    // The approval outbox only sends to the purchase queue; the purchase app alone receives.
    taskDefinition.addToTaskRolePolicy(
      new PolicyStatement({
        actions: ['sqs:SendMessage'],
        resources: [purchaseApprovalQueueArn],
      }),
    );

    taskDefinition.addContainer('WebContainer', {
      containerName: 'web',
      image: ContainerImage.fromDockerImageAsset(this.webImage),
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
        WORKOPS_PURCHASE_APPROVAL_QUEUE_URL: purchaseApprovalQueueUrl,
        WORKOPS_PURCHASE_WEB_URL: purchaseWebUrl,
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

    const cluster = new Cluster(this, 'EcsCluster', {
      clusterName: `workops-${stage}-cluster`,
      vpc: network.vpc,
    });
    const listener = ApplicationListener.fromApplicationListenerAttributes(this, 'WebHttpListener', {
      defaultPort: 80,
      listenerArn: contractValue(this, 'web-ingress/listener/http-listener-arn'),
      securityGroup: albSecurityGroup,
    });

    const targetGroup = new ApplicationTargetGroup(this, 'WebTargetGroup', {
      vpc: network.vpc,
      targetType: TargetType.IP,
      protocol: ApplicationProtocol.HTTP,
      port: 8080,
      targetGroupName: `workops-${stage}-web-tg`,
      deregistrationDelay: Duration.seconds(30),
      healthCheck: {
        path: '/actuator/health',
        healthyThresholdCount: 2,
        unhealthyThresholdCount: 3,
      },
    });
    const listenerRule = new ApplicationListenerRule(this, 'WebListenerRule', {
      listener,
      priority: 10,
      conditions: [ListenerCondition.pathPatterns(['/*'])],
      action: ListenerAction.forward([targetGroup]),
    });

    // Rolling updates roll back automatically through the deployment circuit breaker.
    this.service = new FargateService(this, 'WebService', {
      cluster,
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

    // workops-api is a separate image and service that other apps call under /api/*.
    const apiLogGroup = new LogGroup(this, 'ApiLogGroup', {
      logGroupName: stagePath(this, 'api'),
      removalPolicy: RemovalPolicy.DESTROY,
      retention: RetentionDays.ONE_WEEK,
    });
    this.apiImage = new DockerImageAsset(this, 'ApiImage', {
      directory: WEB_APP_DIRECTORY,
      file: 'api.Dockerfile',
      platform: Platform.LINUX_ARM64,
    });
    const apiTaskDefinition = new FargateTaskDefinition(this, 'ApiTaskDefinition', {
      family: `workops-${stage}-api`,
      cpu: 512,
      memoryLimitMiB: 1024,
      runtimePlatform: {
        operatingSystemFamily: OperatingSystemFamily.LINUX,
        cpuArchitecture: CpuArchitecture.ARM64,
      },
    });
    apiTaskDefinition.addToTaskRolePolicy(dbConnectStatement);
    apiTaskDefinition.addContainer('ApiContainer', {
      containerName: 'api',
      image: ContainerImage.fromDockerImageAsset(this.apiImage),
      environment: {
        AWS_REGION: Stack.of(this).region,
        SPRING_PROFILES_ACTIVE: 'dev',
        WORKOPS_DB_ENDPOINT_ADDRESS: contractValue(this, 'db/endpoint-address'),
        WORKOPS_DB_PORT: contractValue(this, 'db/port'),
        WORKOPS_DB_NAME: contractValue(this, 'db/name'),
        WORKOPS_COGNITO_USER_POOL_ID: identity.userPoolId,
      },
      logging: LogDrivers.awsLogs({
        logGroup: apiLogGroup,
        streamPrefix: 'api',
      }),
      portMappings: [
        {
          containerPort: 8080,
        },
      ],
    });
    const apiTargetGroup = new ApplicationTargetGroup(this, 'ApiTargetGroup', {
      vpc: network.vpc,
      targetType: TargetType.IP,
      protocol: ApplicationProtocol.HTTP,
      port: 8080,
      targetGroupName: `workops-${stage}-api-tg`,
      deregistrationDelay: Duration.seconds(30),
      healthCheck: {
        path: '/actuator/health',
        healthyThresholdCount: 2,
        unhealthyThresholdCount: 3,
      },
    });
    const apiListenerRule = new ApplicationListenerRule(this, 'ApiListenerRule', {
      listener,
      priority: 5,
      conditions: [ListenerCondition.pathPatterns(['/api/*'])],
      action: ListenerAction.forward([apiTargetGroup]),
    });
    this.apiService = new FargateService(this, 'ApiService', {
      cluster,
      serviceName: `workops-${stage}-api`,
      taskDefinition: apiTaskDefinition,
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
    this.apiService.attachToApplicationTargetGroup(apiTargetGroup);
    this.apiService.node.addDependency(apiListenerRule);
  }
}
