import { BuildEnvironment, ComputeType, LinuxArmBuildImage } from 'aws-cdk-lib/aws-codebuild';

export const GITLEAKS_IMAGE = 'ghcr.io/gitleaks/gitleaks:v8.30.1';
export const TRIVY_IMAGE = 'public.ecr.aws/aquasecurity/trivy:0.71.2';

export function createBuildEnvironment(): BuildEnvironment {
  return {
    buildImage: LinuxArmBuildImage.AMAZON_LINUX_2023_STANDARD_3_0,
    computeType: ComputeType.MEDIUM,
    // Docker runs Gitleaks, Testcontainers, the web image build and Trivy.
    privileged: true,
  };
}

// Gitleaks scans the checked-out files; CodePipeline source artifacts carry no git history.
export function gitleaksCommand(): string {
  return `docker run --rm -v "$CODEBUILD_SRC_DIR:/repo" ${GITLEAKS_IMAGE} dir /repo --redact --no-banner`;
}

// Trivy scans the image that the Assets stage pushed, so the scanned image is the one that gets deployed.
export function trivyCommands(): string[] {
  return [
    'aws ecr get-login-password | docker login --username AWS --password-stdin "${IMAGE_URI%%/*}"',
    'docker pull "$IMAGE_URI"',
    `docker run --rm -v /var/run/docker.sock:/var/run/docker.sock ${TRIVY_IMAGE} image --exit-code 1 --severity HIGH,CRITICAL --no-progress "$IMAGE_URI"`,
  ];
}
