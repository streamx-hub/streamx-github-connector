package com.streamx.ingestion.payload;

import static com.streamx.i18n.MessageProvider.msg;

import com.streamx.exception.GitHubActionException;
import com.streamx.ingestion.IngestionPayload;
import io.cloudevents.CloudEvent;
import java.util.Map;
import org.jboss.logging.Logger;

public class EmptyPayload implements IngestionPayload {

  private static final Logger log = Logger.getLogger(EmptyPayload.class);

  private final String eventType;
  private final String subject;
  private final Map<String, Object> eventData;

  public EmptyPayload(String eventType, String subject, Map<String, Object> eventData) {
    this.eventType = eventType;
    this.subject = subject;
    this.eventData = eventData;
  }

  public EmptyPayload(String eventType, String subject) {
    this(eventType, subject, null);
  }

  @Override
  public CloudEvent resolve() throws GitHubActionException {
    CloudEvent event = CloudEventFactory.createEmptyEvent(eventType, subject, eventData);
    if (log.isDebugEnabled()) {
      log.debug(msg.cloudEventDebug(event.getType(), event.getSubject()));
    }
    return event;
  }
}
