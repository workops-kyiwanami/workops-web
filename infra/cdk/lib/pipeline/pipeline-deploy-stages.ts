import { Stack, Stage } from 'aws-cdk-lib';
import { Construct } from 'constructs';
import { WebStack } from '../web/web-stack';

export class WebStage extends Stage {
  public readonly webStack: WebStack;

  constructor(scope: Construct, id: string) {
    super(scope, id, {
      env: {
        account: Stack.of(scope).account,
        region: Stack.of(scope).region,
      },
    });

    this.webStack = new WebStack(this, 'WebStack', {});
  }
}
