package com.streamx.ingestion.payload;

import com.streamx.exception.GitHubActionException;
import com.streamx.ingestion.IngestionPayload;
import io.cloudevents.CloudEvent;
import org.jboss.logging.Logger;

public class KeyPayload implements IngestionPayload {

  private static final Logger log = Logger.getLogger(KeyPayload.class);

  private final String eventType;
  private final String key;

  public KeyPayload(String eventType, String key) {
    this.eventType = eventType;
    this.key = key;
  }

  @Override
  public CloudEvent resolve() throws GitHubActionException {
    CloudEvent event = CloudEventFactory.createUnpublishEvent(eventType, key);
    if (log.isDebugEnabled()) {
      log.debugf("Cloud event: type=%s, subject=%s", event.getType(), event.getSubject());
    }
    return event;
  }
}
