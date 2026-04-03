package com.streamx.githhub.action;

import static com.streamx.githhub.Constants.EVENT_TYPE;
import static com.streamx.githhub.Constants.INGESTION_SOURCE_PROVIDER;
import static com.streamx.githhub.Constants.INGESTION_SUBJECT;
import static com.streamx.githhub.Constants.STREAMX_INGESTION_TOKEN;
import static com.streamx.githhub.Constants.STREAMX_INGESTION_URL;
import static com.streamx.i18n.MessageProvider.msg;

import com.streamx.clients.ingestion.StreamxClient;
import com.streamx.clients.ingestion.exceptions.StreamxClientException;
import com.streamx.clients.ingestion.publisher.Publisher;
import com.streamx.exception.GitHubActionException;
import com.streamx.exception.MissingRequiredInputException;
import com.streamx.githhub.provider.DataSourceProvider;
import com.streamx.githhub.utils.EventDataParser;
import com.streamx.ingestion.IngestionConfig;
import com.streamx.ingestion.StreamxClientProvider;
import com.streamx.ingestion.payload.EmptyPayload;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.format.EventFormat;
import io.cloudevents.jackson.JsonFormat;
import io.quarkiverse.githubaction.Action;
import io.quarkiverse.githubaction.Commands;
import io.quarkiverse.githubaction.Context;
import io.quarkiverse.githubaction.Inputs;
import io.quarkiverse.githubapp.event.PullRequest;
import io.quarkus.arc.All;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.jboss.logging.Logger;
import org.kohsuke.github.GHEventPayload;

@ApplicationScoped
public class StreamxGitHubAction {

  private static final EventFormat EVENT_FORMAT = new JsonFormat();

  @Inject
  Logger log;
  @Inject
  StreamxClientProvider streamxClientProvider;
  @Inject
  IngestionConfig ingestionConfig;
  @Inject
  @All
  List<DataSourceProvider> dataSourceProviders;

  @Action
  void onPullRequest(Commands commands, Inputs inputs, Context context,
      @PullRequest GHEventPayload.PullRequest payload) throws GitHubActionException {
    commands.notice(msg.startingSyncAction());
    executeWithSourceProvider(commands, inputs, context, payload);
    commands.notice(msg.syncActionFinished());
  }

  @Action
  void onEvent(Commands commands, Inputs inputs, Context context)
      throws GitHubActionException {
    Optional<String> sourceProvider = inputs.get(INGESTION_SOURCE_PROVIDER);
    commands.notice(msg.startingIngestAction());
    if (sourceProvider.isPresent()) {
      executeWithSourceProvider(commands, inputs, context, null);
    } else {
      executeWithSubject(commands, inputs);
    }
    commands.notice(msg.ingestActionFinished());
  }

  private void executeWithSourceProvider(Commands commands, Inputs inputs, Context context,
      GHEventPayload payload) throws GitHubActionException {
    try {
      assertRequiredInputParameters(inputs, STREAMX_INGESTION_URL, EVENT_TYPE,
          INGESTION_SOURCE_PROVIDER);
    } catch (MissingRequiredInputException exc) {
      commands.error(exc.getMessage());
      throw exc;
    }

    String streamxIngestionUrl = inputs.getRequired(STREAMX_INGESTION_URL);
    Optional<String> streamxIngestionToken = inputs.get(STREAMX_INGESTION_TOKEN);

    try (StreamxClient streamxClient = streamxClientProvider.createStreamxClient(
        streamxIngestionUrl, streamxIngestionToken)) {
      DataSourceProvider dataSourceProvider = getDataSourceProvider(inputs);
      log.debug(msg.usingDataSourceProvider(dataSourceProvider.getName()));
      List<CloudEvent> ingestionPayload = dataSourceProvider.createPayload(inputs, context,
          payload);
      if (Objects.isNull(ingestionPayload) || ingestionPayload.isEmpty()) {
        log.info(msg.noPayloadMessagesToIngest());
      } else {
        log.info(msg.foundPayloadMessages(ingestionPayload.size()));
        ingestionPayload.forEach(event -> logMessageNotice(commands, event));

        Publisher publisher = streamxClient.newPublisher();
        List<List<CloudEvent>> chunkedPayload = chunkedPayload(ingestionPayload);
        chunkedPayload.forEach(partition -> sendChunk(commands, publisher, partition));
      }
    } catch (StreamxClientException exc) {
      String errMsg = msg.failedToInitIngestion(exc.getMessage());
      log.error(errMsg, exc);
      commands.error(errMsg);
      throw new GitHubActionException(errMsg, exc);
    } catch (GitHubActionException exc) {
      log.error(exc.getMessage(), exc);
      commands.error(exc.getMessage());
      throw exc;
    }
  }

  private void executeWithSubject(Commands commands, Inputs inputs) throws GitHubActionException {
    try {
      assertRequiredInputParameters(inputs, STREAMX_INGESTION_URL, EVENT_TYPE,
          INGESTION_SUBJECT);
    } catch (MissingRequiredInputException exc) {
      commands.error(exc.getMessage());
      throw exc;
    }

    String subject = inputs.getRequired(INGESTION_SUBJECT);
    String eventType = inputs.getRequired(EVENT_TYPE);
    String streamxIngestionUrl = inputs.getRequired(STREAMX_INGESTION_URL);
    Optional<String> streamxIngestionToken = inputs.get(STREAMX_INGESTION_TOKEN);

    try (StreamxClient streamxClient = streamxClientProvider.createStreamxClient(
        streamxIngestionUrl, streamxIngestionToken)) {
      Map<String, Object> eventData = EventDataParser.parse(inputs);
      EmptyPayload emptyPayload = new EmptyPayload(eventType, subject, eventData);

      CloudEvent event = emptyPayload.resolve();
      logMessageNotice(commands, event);

      Publisher publisher = streamxClient.newPublisher();
      publisher.send(event);
      commands.notice(msg.cloudEventSentSuccessfully(subject));
    } catch (GitHubActionException exc) {
      log.error(exc.getMessage(), exc);
      commands.error(exc.getMessage());
      throw exc;
    } catch (StreamxClientException exc) {
      String errMsg = msg.failedToExecuteStreamxClient(exc.getMessage());
      log.error(errMsg, exc);
      commands.error(errMsg);
      throw new GitHubActionException(errMsg, exc);
    }
  }

  private void sendChunk(Commands commands, Publisher publisher,
      List<CloudEvent> chunk) {
    try {
      publisher.send(chunk);
      chunk.forEach(event -> {
        String subject = event.getSubject();
        if (subject != null) {
          commands.notice(msg.cloudEventSentSuccessfully(subject));
        }
      });
    } catch (StreamxClientException exc) {
      String errMsg = msg.failedToExecuteStreamxClient(exc.getMessage());
      log.error(errMsg, exc);
      commands.error(errMsg);
    }
  }

  private List<List<CloudEvent>> chunkedPayload(List<CloudEvent> ingestionPayload)
      throws GitHubActionException {
    List<CloudEvent> batch = new ArrayList<>();
    int batchSize = 0;

    List<List<CloudEvent>> result = new ArrayList<>();
    Iterator<CloudEvent> it = ingestionPayload.iterator();
    while (it.hasNext()) {
      CloudEvent event = it.next();

      int size = calculateEventSize(event);
      long batchSizeLimit = ingestionConfig.batchSourceProviderBatchSizeInBytes();
      if (size > batchSizeLimit) {
        String subject = Optional.ofNullable(event.getSubject()).orElse("Unknown");
        log.debug(msg.payloadSizeExceedsLimit(subject, batchSizeLimit));
        continue;
      }
      if ((batchSize + size) > batchSizeLimit) {
        result.add(batch);
        batch = new ArrayList<>();
        batchSize = 0;
      }
      batch.add(event);
      batchSize += size;
    }
    if (batchSize > 0) {
      result.add(batch);
    }
    return result;
  }

  private int calculateEventSize(CloudEvent event) throws GitHubActionException {
    byte[] serialized = EVENT_FORMAT.serialize(event);
    if (serialized == null) {
      throw new GitHubActionException(msg.failedToSerializeCloudEvent());
    }
    return serialized.length;
  }

  private void logMessageNotice(Commands commands, CloudEvent event) {
    String subject = event.getSubject() != null ? event.getSubject() : StringUtils.EMPTY;
    String type = event.getType() != null ? event.getType() : StringUtils.EMPTY;
    commands.notice(msg.sendingCloudEvent(subject, type));
  }

  private DataSourceProvider getDataSourceProvider(Inputs inputs) throws GitHubActionException {
    String sourceProviderName = Optional.of(inputs).map(i -> i.get(INGESTION_SOURCE_PROVIDER))
        .filter(Optional::isPresent).map(Optional::get).orElseThrow(
            () -> new MissingRequiredInputException(
                msg.missingRequiredInputParameter(INGESTION_SOURCE_PROVIDER)));
    return dataSourceProviders.stream()
        .filter(provider -> StringUtils.equals(sourceProviderName, provider.getName())).findFirst()
        .orElseThrow(() -> new UnsupportedOperationException(
            msg.unsupportedDataSourceProvider(sourceProviderName)));
  }

  private void assertRequiredInputParameters(Inputs inputs, String... inputNames)
      throws MissingRequiredInputException {
    for (String inputName : inputNames) {
      Optional<String> inputOpt = inputs.get(inputName);
      if (inputOpt.isEmpty()) {
        throw new MissingRequiredInputException(
            msg.missingRequiredInputParameter(inputName));
      }
    }
  }

}
