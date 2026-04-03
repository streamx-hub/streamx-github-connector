package com.streamx.githhub.provider.common;

import static com.streamx.githhub.Constants.EVENT_TYPE;
import static com.streamx.i18n.MessageProvider.msg;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import com.streamx.githhub.Constants;
import com.streamx.githhub.provider.AbstractSourceProvider;
import com.streamx.githhub.utils.FilesUtils;
import com.streamx.ingestion.payload.FilePayload;
import io.cloudevents.CloudEvent;
import io.quarkiverse.githubaction.Context;
import io.quarkiverse.githubaction.Inputs;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;
import org.kohsuke.github.GHEventPayload;

@ApplicationScoped
public class BatchSourceProvider extends AbstractSourceProvider {

  public static final String NAME = "BatchSourceProvider";

  @Inject
  Logger log;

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
    assertProviderRequiredInputParameters(inputs, Constants.STREAMX_INGESTION_URL,
        Constants.EVENT_TYPE, Constants.INGESTION_INCLUDE_PATTERNS);
    try {
      String eventType = getInputString(inputs, EVENT_TYPE);
      String workspace = getWorkspace(inputs, context.getGitHubWorkspace());
      String[] includePatterns = getIncludePatterns(inputs);
      Map<String, Object> eventData = getEventData(inputs);
      if (log.isDebugEnabled()) {
        log.debug(msg.creatingIngestionPayload());
        log.debug(msg.debugEventType(eventType));
        log.debug(msg.debugWorkspace(workspace));
        log.debug(msg.debugIncludePatterns(String.valueOf(includePatterns)));
      }
      Set<String> paths = FilesUtils.listFilteredFiles(workspace, includePatterns);
      return transformToCloudEvents(paths, eventType, workspace, eventData);
    } catch (IOException exc) {
      log.error(exc.getMessage(), exc);
      return Collections.emptyList();
    }
  }

  private List<CloudEvent> transformToCloudEvents(Set<String> paths,
      String eventType, String workspace, Map<String, Object> eventData) {
    if (Objects.isNull(paths) || paths.isEmpty()) {
      return Collections.emptyList();
    }
    return paths.stream()
        .map(path -> {
          try {
            return new FilePayload(eventType, workspace, path, eventData).resolve();
          } catch (GitHubActionException exc) {
            log.error(exc.getMessage(), exc);
            return null;
          }
        })
        .filter(Objects::nonNull)
        .collect(Collectors.toList());
  }

}
