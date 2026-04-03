package com.streamx.githhub.provider.git;

import static com.streamx.githhub.Constants.DELETED_EVENT_TYPE;
import static com.streamx.githhub.Constants.EVENT_TYPE;
import static com.streamx.githhub.Constants.INGESTION_INCLUDE_PATTERNS;
import static com.streamx.i18n.MessageProvider.msg;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import com.streamx.githhub.Constants;
import com.streamx.githhub.provider.AbstractSourceProvider;
import com.streamx.githhub.utils.FilesUtils;
import com.streamx.ingestion.IngestionPayload;
import com.streamx.ingestion.payload.EmptyPayload;
import com.streamx.ingestion.payload.FilePayload;
import io.cloudevents.CloudEvent;
import io.quarkiverse.githubaction.Context;
import io.quarkiverse.githubaction.Inputs;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;
import org.kohsuke.github.GHEventPayload;
import org.kohsuke.github.GHEventPayload.PullRequest;

@ApplicationScoped
public class PullRequestDiffDataSourceProvider extends AbstractSourceProvider {

  public static final String NAME = "PullRequestDiffSourceProvider";
  private static final Logger log = Logger.getLogger(PullRequestDiffDataSourceProvider.class);

  @Inject
  GitService gitService;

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
  public List<CloudEvent> createPayload(Inputs inputs, Context context,
      GHEventPayload eventPayload)
      throws GitHubActionException {
    if (eventPayload instanceof PullRequest pullRequest) {
      assertProviderRequiredInputParameters(inputs, Constants.STREAMX_INGESTION_URL,
          Constants.EVENT_TYPE, INGESTION_INCLUDE_PATTERNS);

      try {
        int commits = pullRequest.getPullRequest().getCommits();
        String eventType = getInputString(inputs, EVENT_TYPE);
        String deletedEventType = Optional.ofNullable(
            getInputString(inputs, DELETED_EVENT_TYPE)).orElse(eventType);

        String workspace = getWorkspace(inputs, context.getGitHubWorkspace());

        String[] includePatterns = null;
        Optional<String> filePatternsInputOpt = inputs.get(INGESTION_INCLUDE_PATTERNS);
        if (filePatternsInputOpt.isPresent()) {
          includePatterns = objectMapper.readValue(filePatternsInputOpt.get(), String[].class);
        }
        Map<String, Object> eventData = getEventData(inputs);
        DiffResult diffResult = gitService.getDiff(workspace, commits);
        return processDiffResult(
            diffResult, includePatterns, workspace, eventType, deletedEventType, eventData);
      } catch (IOException exc) {
        log.error(exc.getMessage(), exc);
        return Collections.emptyList();
      }
    } else {
      throw new IllegalArgumentException(msg.expectedPullRequestPayload());
    }
  }

  private List<CloudEvent> processDiffResult(DiffResult diffResult,
      String[] includePatterns, String workspace,
      String eventType, String deletedEventType, Map<String, Object> eventData) {
    List<CloudEvent> modifiedMessages = transformToCloudEvents(
        diffResult.getModifiedPaths(),
        includePatterns, workspace, eventType, true, eventData);
    List<CloudEvent> result = new ArrayList<>(modifiedMessages);
    List<CloudEvent> deletedMessages = transformToCloudEvents(
        diffResult.getDeletedPaths(),
        includePatterns, workspace, deletedEventType, false, eventData);
    result.addAll(deletedMessages);
    return result;
  }

  private List<CloudEvent> transformToCloudEvents(Set<String> paths, String[] includePatterns,
      String workspace, String eventType, boolean includePayload,
      Map<String, Object> eventData) {
    if (Objects.isNull(paths) || paths.isEmpty()) {
      return Collections.emptyList();
    }
    return paths.stream()
        .filter(path -> Objects.isNull(includePatterns) || FilesUtils.isValidPath(path,
            includePatterns))
        .map(path -> getIngestionPayload(includePayload, workspace, path, eventType, eventData))
        .map(payload -> {
          try {
            return payload.resolve();
          } catch (GitHubActionException exc) {
            log.error(exc.getMessage(), exc);
            return null;
          }
        })
        .filter(Objects::nonNull)
        .collect(Collectors.toList());
  }

  private IngestionPayload getIngestionPayload(boolean includePayload, String workspace,
      String path, String eventType, Map<String, Object> eventData) {
    if (!includePayload) {
      return new EmptyPayload(eventType, path, eventData);
    } else {
      return new FilePayload(eventType, workspace, path, eventData);
    }
  }

}
