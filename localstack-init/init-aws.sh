#!/bin/bash
set -e

echo ">>> Criando bucket S3..."
awslocal s3 mb s3://payflow-receipts

echo ">>> Criando tópico SNS..."
TOPIC_ARN=$(awslocal sns create-topic --name payment-events-topic --query 'TopicArn' --output text)

echo ">>> Criando fila SQS..."
QUEUE_URL=$(awslocal sqs create-queue --queue-name receipt-generation-queue --query 'QueueUrl' --output text)
QUEUE_ARN=$(awslocal sqs get-queue-attributes --queue-url "$QUEUE_URL" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

echo ">>> Inscrevendo fila SQS no tópico SNS (com RawMessageDelivery=true)..."
awslocal sns subscribe \
  --topic-arn "$TOPIC_ARN" \
  --protocol sqs \
  --notification-endpoint "$QUEUE_ARN" \
  --attributes RawMessageDelivery=true

echo ">>> Infraestrutura LocalStack pronta!"