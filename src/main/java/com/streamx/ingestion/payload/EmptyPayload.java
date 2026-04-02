package com.streamx.ingestion.payload;

import static com.streamx.i18n.MessageProvider.msg;

import com.streamx.exception.GitHubActionException;
import com.streamx.ingestion.IngestionPayload;
import io.cloudevents.CloudEvent;
import org.jboss.logging.Logger;

public class EmptyPayload implements IngestionPayload {

  private static final Logger log = Logger.getLogger(EmptyPayload.class);

  private final String eventType;
  private final String subject;

  public EmptyPayload(String eventType, String subject) {
    this.eventType = eventType;
    this.subject = subject;
  }

  @Override
  public CloudEvent resolve() throws GitHubActionException {
    CloudEvent event = CloudEventFactory.createEventWithKey(eventType, subject);
    if (log.isDebugEnabled()) {
      log.debug(msg.cloudEventDebug(event.getType(), event.getSubject()));
    }
    return event;
  }
}
