package com.streamx.ingestion.payload;

import static com.streamx.i18n.MessageProvider.msg;

import com.streamx.exception.GitHubActionException;
import com.streamx.ingestion.IngestionPayload;
import io.cloudevents.CloudEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.jboss.logging.Logger;

public class FilePayload implements IngestionPayload {

  private static final Logger log = Logger.getLogger(FilePayload.class);

  private final String eventType;
  private final String workspace;
  private final String filePath;
  private final String absolutePath;
  private final Map<String, Object> eventData;

  public FilePayload(String eventType, String workspace, String filePath,
      Map<String, Object> eventData) {
    this.eventType = eventType;
    this.workspace = workspace;
    this.filePath = filePath;
    this.absolutePath = resolveAbsolutPath();
    this.eventData = eventData;
  }

  public FilePayload(String eventType, String workspace, String filePath) {
    this(eventType, workspace, filePath, null);
  }

  private String resolveAbsolutPath() {
    return StringUtils.startsWith(filePath, File.separator)
        ? workspace + filePath :
        workspace + File.separator + filePath;
  }

  @Override
  public CloudEvent resolve() throws GitHubActionException {
    byte[] bytes = readBytes(absolutePath);
    if (log.isDebugEnabled()) {
      log.debug(msg.readFileDebug(absolutePath, bytes.length));
    }
    CloudEvent event = CloudEventFactory.createEventWithData(eventType, filePath, bytes,
        eventData);
    if (log.isDebugEnabled()) {
      log.debug(msg.cloudEventDebug(event.getType(), event.getSubject()));
    }
    return event;
  }

  private byte[] readBytes(String data) throws GitHubActionException {
    Path path = Path.of(data);
    try {
      return Files.readAllBytes(path);
    } catch (NoSuchFileException e) {
      throw new GitHubActionException(msg.cannotReadFile(data, e.getMessage()), e);
    } catch (IOException e) {
      throw new GitHubActionException(msg.failedToReadFile(data, e.getMessage()), e);
    }
  }

}
