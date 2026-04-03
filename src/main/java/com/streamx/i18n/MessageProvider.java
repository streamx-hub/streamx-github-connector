package com.streamx.i18n;

public final class MessageProvider {

  public static final MessageProvider msg = new MessageProvider();

  private MessageProvider() {
  }

  public String startingSyncAction() {
    return "Starting StreamX sync action";
  }

  public String syncActionFinished() {
    return "StreamX sync action has finished";
  }

  public String startingIngestAction() {
    return "Starting StreamX ingest action";
  }

  public String ingestActionFinished() {
    return "StreamX ingest action has finished";
  }


  public String sendingCloudEvent(String subject, String type) {
    return String.format("Sending CloudEvent: subject='%s', type='%s'", subject, type);
  }

  public String cloudEventSentSuccessfully(String name) {
    return String.format("CloudEvent '%s' was sent successfully.", name);
  }

  public String cloudEventDebug(String type, String subject) {
    return String.format("CloudEvent: type=%s, subject=%s", type, subject);
  }


  public String missingRequiredInputParameter(String name) {
    return String.format("Missing required %s input parameter. StreamX ingestion skipped.", name);
  }

  public String providerMissingRequiredInput(String name) {
    return String.format("Provider is missing required input parameter: %s", name);
  }


  public String unsupportedDataSourceProvider(String name) {
    return String.format("Unsupported data source provider '%s'. StreamX ingestion skipped.", name);
  }

  public String usingDataSourceProvider(String name) {
    return String.format("Using data source provider '%s'", name);
  }


  public String failedToInitIngestion(String message) {
    return String.format("Failed to init StreamX ingestion: %s", message);
  }

  public String failedToExecuteStreamxClient(String message) {
    return String.format("Failed to execute StreamX client: %s", message);
  }

  public String failedToSerializeCloudEvent() {
    return "Failed to serialize CloudEvent for size calculation";
  }

  public String failedToSerializeCloudEventData(String message) {
    return String.format("Failed to serialize CloudEvent data to JSON: %s", message);
  }

  public String failedToParseEventData(String message) {
    return String.format("Failed to parse event-data JSON: %s", message);
  }


  public String noPayloadMessagesToIngest() {
    return "No payload messages to ingest.";
  }

  public String foundPayloadMessages(int count) {
    return String.format("Found %d payload messages for ingestion.", count);
  }

  public String payloadSizeExceedsLimit(String subject, long limit) {
    return String.format(
        "Ingestion payload size of subject [%s] exceeds limit of %d.",
        subject, limit);
  }


  public String cannotReadFile(String path, String message) {
    return String.format("Can not read file %s: %s", path, message);
  }

  public String failedToReadFile(String path, String message) {
    return String.format("Failed to read file %s: %s", path, message);
  }

  public String readFileDebug(String path, int length) {
    return String.format("Read file: %s, bytes length: %d", path, length);
  }


  public String readExternalResourceDebug(String url, int length) {
    return String.format("Read external resource: %s, bytes length: %d", url, length);
  }

  public String externalResourceRequestFailed(String url, String message) {
    return String.format("Request for external resource %s data has failed: %s", url, message);
  }


  public String gitHeadCannotResolve(String workspace) {
    return String.format("Git HEAD^{tree} can not resolve for %s", workspace);
  }

  public String gitRevCannotResolve(String rev, String workspace) {
    return String.format("Git %s can not resolve for %s", rev, workspace);
  }

  public String diffCommandFailed(String message) {
    return String.format("Diff GIT command has failed: %s", message);
  }

  public String diffExecutionFailed(String message) {
    return String.format("Diff GIT execution has failed: %s", message);
  }

  public String gitRepositoryNotFound(String workspace) {
    return String.format("Git repository not found for %s", workspace);
  }


  public String creatingIngestionPayload() {
    return "Creating ingestion payload for options:";
  }

  public String debugEventType(String type) {
    return String.format("event type: %s", type);
  }

  public String debugWorkspace(String workspace) {
    return String.format("workspace: %s", workspace);
  }

  public String debugIncludePatterns(String patterns) {
    return String.format("include patterns: %s", patterns);
  }

  public String debugExternalUrl(String url) {
    return String.format("externalUrl: %s", url);
  }

  public String debugSubject(String subject) {
    return String.format("subject: %s", subject);
  }


  public String expectedPullRequestPayload() {
    return "Expected PullRequest eventPayload instance";
  }
}
