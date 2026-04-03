package com.streamx.githhub.provider.common;

import static com.streamx.githhub.Constants.EVENT_TYPE;
import static com.streamx.githhub.Constants.EXTERNAL_RESOURCE_URL;
import static com.streamx.githhub.Constants.INGESTION_SUBJECT;
import static com.streamx.githhub.Constants.STREAMX_INGESTION_URL;
import static com.streamx.i18n.MessageProvider.msg;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import com.streamx.githhub.provider.AbstractSourceProvider;
import com.streamx.ingestion.IngestionConfig;
import com.streamx.ingestion.payload.ExternalUrlPayload;
import io.cloudevents.CloudEvent;
import io.quarkiverse.githubaction.Context;
import io.quarkiverse.githubaction.Inputs;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import org.apache.http.impl.client.CloseableHttpClient;
import org.jboss.logging.Logger;
import org.kohsuke.github.GHEventPayload;

@ApplicationScoped
public class ExternalSourceProvider extends AbstractSourceProvider {

  public static final String NAME = "ExternalSourceProvider";

  private static final Logger log = Logger.getLogger(ExternalSourceProvider.class);

  private static final String[] PROVIDER_REQUIRED_INPUT_PARAMETERS = new String[]{
      STREAMX_INGESTION_URL, EVENT_TYPE, EXTERNAL_RESOURCE_URL, INGESTION_SUBJECT};

  @Inject
  CloseableHttpClient httpClient;

  @Inject
  IngestionConfig ingestionConfig;

  ObjectMapper objectMapper = new ObjectMapper();

  @Override
  public String getName() {
    return NAME;
  }

  @Override
  public ObjectMapper getMapper() {
    return objectMapper;
  }

  @Override
  public List<CloudEvent> createPayload(Inputs inputs, Context context, GHEventPayload payload)
      throws GitHubActionException {
    assertProviderRequiredInputParameters(inputs, PROVIDER_REQUIRED_INPUT_PARAMETERS);

    String eventType = getInputString(inputs, EVENT_TYPE);
    String externalUrl = getInputString(inputs, EXTERNAL_RESOURCE_URL);
    String subject = getInputString(inputs, INGESTION_SUBJECT);
    Map<String, Object> eventData = getEventData(inputs);
    if (log.isDebugEnabled()) {
      log.debug(msg.creatingIngestionPayload());
      log.debug(msg.debugEventType(eventType));
      log.debug(msg.debugExternalUrl(externalUrl));
      log.debug(msg.debugSubject(subject));
    }
    ExternalUrlPayload externalUrlPayload = new ExternalUrlPayload(httpClient, eventType,
        externalUrl);
    externalUrlPayload.setSubject(subject);
    externalUrlPayload.setEventData(eventData);
    externalUrlPayload.setSocketTimeout(ingestionConfig.connectionSocketTimeoutMillis());
    externalUrlPayload.setConnectionTimeout(ingestionConfig.connectionTimeoutMillis());

    CloudEvent event = externalUrlPayload.resolve();
    return List.of(event);
  }

}
