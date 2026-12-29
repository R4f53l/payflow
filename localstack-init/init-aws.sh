#!/bin/bash
set -e

echo ">>> Criando bucket S3..."
awslocal s3 mb s3://payflow-receipts

echo ">>> Criando tópico SNS..."
TOPIC_ARN=$(awslocal sns create-topic --name payment-events-topic --query 'TopicArn' --output text)


echo ">>> Criando fila DLQ..."
DLQ_URL=$(awslocal sqs create-queue --queue-name receipt-generation-dlq --query 'QueueUrl' --output text)
DLQ_ARN=$(awslocal sqs get-queue-attributes --queue-url "$DLQ_URL" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

echo ">>> Criando fila SQS principal com RedrivePolicy (maxReceiveCount=3)..."
cat <<EOF > /tmp/queue-attrs.json
{
  "RedrivePolicy": "{\"deadLetterTargetArn\":\"$DLQ_ARN\",\"maxReceiveCount\":\"3\"}"
}
EOF

echo ">>> Criando fila SQS..."
QUEUE_URL=$(awslocal sqs create-queue \
  --queue-name receipt-generation-queue \
  --attributes file:///tmp/queue-attrs.json \
  --query 'QueueUrl' --output text)
QUEUE_ARN=$(awslocal sqs get-queue-attributes --queue-url "$QUEUE_URL" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

echo ">>> Inscrevendo fila SQS no tópico SNS (com RawMessageDelivery=true)..."
awslocal sns subscribe \
  --topic-arn "$TOPIC_ARN" \
  --protocol sqs \
  --notification-endpoint "$QUEUE_ARN" \
  --attributes RawMessageDelivery=true

echo ">>> Infraestrutura LocalStack pronta!"