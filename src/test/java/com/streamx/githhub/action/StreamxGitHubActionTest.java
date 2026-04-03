package com.streamx.githhub.action;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.streamx.clients.ingestion.StreamxClient;
import com.streamx.clients.ingestion.exceptions.StreamxClientException;
import com.streamx.clients.ingestion.publisher.Publisher;
import com.streamx.exception.GitHubActionException;
import com.streamx.exception.MissingRequiredInputException;
import com.streamx.githhub.Constants;
import com.streamx.githhub.provider.DataSourceProvider;
import com.streamx.ingestion.IngestionConfig;
import com.streamx.ingestion.StreamxClientProvider;
import com.streamx.ingestion.payload.CloudEventFactory;
import io.cloudevents.CloudEvent;
import io.quarkiverse.githubaction.Commands;
import io.quarkiverse.githubaction.Context;
import io.quarkiverse.githubaction.Inputs;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.jboss.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kohsuke.github.GHEventPayload;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StreamxGitHubActionTest {

  private static final String TEST_EVENT_TYPE =
      "com.streamx.blueprints.web-resource.published.v1";

  private StreamxGitHubAction action;

  @Mock
  private Logger logger;
  @Mock
  private Commands commands;
  @Mock
  private Inputs inputs;
  @Mock
  private Context context;
  @Mock
  private StreamxClientProvider streamxClientProvider;
  @Mock
  private StreamxClient streamxClient;
  @Mock
  private Publisher publisher;
  @Mock
  private IngestionConfig ingestionConfig;
  @Mock
  private DataSourceProvider dataSourceProvider;
  @Mock
  private GHEventPayload.PullRequest eventPayload;

  @BeforeEach
  public void setUp() throws StreamxClientException {
    action = new StreamxGitHubAction();
    action.log = logger;
    action.streamxClientProvider = streamxClientProvider;
    action.ingestionConfig = ingestionConfig;
    action.dataSourceProviders = Collections.singletonList(dataSourceProvider);

    lenient().when(streamxClientProvider.createStreamxClient(any(), any()))
        .thenReturn(streamxClient);
    lenient().when(streamxClient.newPublisher()).thenReturn(publisher);
    lenient().when(ingestionConfig.batchSourceProviderBatchSizeInBytes()).thenReturn(3000000L);
    lenient().when(dataSourceProvider.getName())
        .thenReturn("test_source_provider");
  }

  // --- Ingest with source-provider tests ---

  @Test
  public void testIngestShouldValidateIngestionUrl() throws GitHubActionException {
    when(inputs.get(Constants.INGESTION_SOURCE_PROVIDER))
        .thenReturn(Optional.of("test_source_provider"));

    assertThrows(MissingRequiredInputException.class,
        () -> action.onEvent(commands, inputs, context));
    verify(commands, times(1)).error(
        "Missing required streamx-ingestion-url input parameter. StreamX ingestion skipped.");
  }

  @Test
  public void testIngestShouldValidateEventType() throws GitHubActionException {
    when(inputs.get(Constants.INGESTION_SOURCE_PROVIDER))
        .thenReturn(Optional.of("test_source_provider"));
    when(inputs.get(Constants.STREAMX_INGESTION_URL))
        .thenReturn(Optional.of("https://ingestion.streamx.com"));

    assertThrows(MissingRequiredInputException.class,
        () -> action.onEvent(commands, inputs, context));
    verify(commands, times(1)).error(
        "Missing required event-type input parameter. StreamX ingestion skipped.");
  }

  @Test
  public void testIngestWithSourceProviderShouldSendMessage()
      throws StreamxClientException, GitHubActionException {
    mockIngestWithSourceProviderInputParameters();

    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test/streamx.html", "Test content".getBytes());
    when(dataSourceProvider.createPayload(inputs, context, null))
        .thenReturn(List.of(event));

    action.onEvent(commands, inputs, context);

    verify(streamxClient, times(1)).newPublisher();
    verify(publisher, times(1)).send(anyList());
  }

  // --- Ingest with subject tests ---

  @Test
  public void testIngestWithSubjectShouldValidateSubject() throws GitHubActionException {
    lenient().when(inputs.get(Constants.STREAMX_INGESTION_URL))
        .thenReturn(Optional.of("https://ingestion.streamx.com"));
    lenient().when(inputs.get(Constants.EVENT_TYPE))
        .thenReturn(Optional.of(TEST_EVENT_TYPE));

    assertThrows(MissingRequiredInputException.class,
        () -> action.onEvent(commands, inputs, context));
    verify(commands, times(1)).error(
        "Missing required subject input parameter. StreamX ingestion skipped.");
  }

  @Test
  public void testIngestWithSubjectShouldSendMessage()
      throws StreamxClientException, GitHubActionException {
    mockIngestWithSubjectInputParameters();

    action.onEvent(commands, inputs, context);

    verify(streamxClient, times(1)).newPublisher();
    verify(publisher, times(1)).send(argThat((CloudEvent event) ->
        "pages/my-page.html".equals(event.getSubject())));
  }

  @Test
  public void testIngestWithSubjectAndEventDataShouldSendMessageWithData()
      throws StreamxClientException, GitHubActionException {
    mockIngestWithSubjectInputParameters();
    lenient().when(inputs.get(Constants.EVENT_DATA))
        .thenReturn(Optional.of("{\"type\": \"web-resource/static\"}"));

    action.onEvent(commands, inputs, context);

    verify(streamxClient, times(1)).newPublisher();
    verify(publisher, times(1)).send(argThat((CloudEvent event) ->
        "pages/my-page.html".equals(event.getSubject())
            && event.getData() != null));
  }

  // --- Sync tests (onPullRequest) ---

  @Test
  public void testSyncShouldValidateIngestionUrl() throws GitHubActionException {
    assertThrows(MissingRequiredInputException.class,
        () -> action.onPullRequest(commands, inputs, context, eventPayload));
    verify(commands, times(1)).error(
        "Missing required streamx-ingestion-url input parameter. StreamX ingestion skipped.");
  }

  @Test
  public void testSyncShouldSendMessage() throws StreamxClientException,
      GitHubActionException {
    mockSyncInputParameters();

    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test/streamx.html", "Test content".getBytes());
    when(dataSourceProvider.createPayload(inputs, context, eventPayload))
        .thenReturn(List.of(event));

    action.onPullRequest(commands, inputs, context, eventPayload);

    verify(streamxClient, times(1)).newPublisher();
    verify(publisher, times(1)).send(anyList());
  }

  @Test
  public void testSyncShouldSendInPartitions() throws StreamxClientException,
      GitHubActionException {
    mockSyncInputParameters();
    reset(ingestionConfig);
    when(ingestionConfig.batchSourceProviderBatchSizeInBytes()).thenReturn(400L);

    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test/streamx.html", "Test content".getBytes());
    when(dataSourceProvider.createPayload(inputs, context, eventPayload))
        .thenReturn(List.of(event, event, event));

    action.onPullRequest(commands, inputs, context, eventPayload);

    verify(streamxClient, times(1)).newPublisher();
    verify(publisher, times(3)).send(anyList());
  }

  @Test
  public void testSyncShouldNotSendWhenSizeIsOverLimits() throws StreamxClientException,
      GitHubActionException {
    mockSyncInputParameters();
    reset(ingestionConfig);
    when(ingestionConfig.batchSourceProviderBatchSizeInBytes()).thenReturn(400L);

    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test/streamx.html", "Test content".getBytes());
    byte[] largeContent = new byte[500];
    java.util.Arrays.fill(largeContent, (byte) 'X');
    CloudEvent invalidEvent = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test/streamx2.html", largeContent);
    when(dataSourceProvider.createPayload(inputs, context, eventPayload))
        .thenReturn(List.of(event, invalidEvent));

    action.onPullRequest(commands, inputs, context, eventPayload);

    verify(streamxClient, times(1)).newPublisher();
    verify(publisher, times(1)).send(anyList());
  }

  // --- Helper methods ---

  private void mockBaseInputParameters() {
    String streamxUrl = "https://ingestion.streamx.com";
    lenient().when(inputs.getRequired(Constants.STREAMX_INGESTION_URL)).thenReturn(streamxUrl);
    lenient().when(inputs.get(Constants.STREAMX_INGESTION_URL))
        .thenReturn(Optional.of(streamxUrl));

    String streamxToken = "streamx_token";
    lenient().when(inputs.getRequired(Constants.STREAMX_INGESTION_TOKEN)).thenReturn(streamxToken);
    lenient().when(inputs.get(Constants.STREAMX_INGESTION_TOKEN))
        .thenReturn(Optional.of(streamxToken));

    lenient().when(inputs.getRequired(Constants.EVENT_TYPE)).thenReturn(TEST_EVENT_TYPE);
    lenient().when(inputs.get(Constants.EVENT_TYPE)).thenReturn(Optional.of(TEST_EVENT_TYPE));
  }

  private void mockIngestWithSourceProviderInputParameters() {
    mockBaseInputParameters();
    String sourceProvider = "test_source_provider";
    lenient().when(inputs.getRequired(Constants.INGESTION_SOURCE_PROVIDER))
        .thenReturn(sourceProvider);
    lenient().when(inputs.get(Constants.INGESTION_SOURCE_PROVIDER))
        .thenReturn(Optional.of(sourceProvider));
  }

  private void mockIngestWithSubjectInputParameters() {
    mockBaseInputParameters();
    String subject = "pages/my-page.html";
    lenient().when(inputs.getRequired(Constants.INGESTION_SUBJECT)).thenReturn(subject);
    lenient().when(inputs.get(Constants.INGESTION_SUBJECT)).thenReturn(Optional.of(subject));
  }

  private void mockSyncInputParameters() {
    mockIngestWithSourceProviderInputParameters();
  }

}
