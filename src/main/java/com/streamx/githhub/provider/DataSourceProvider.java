package com.streamx.githhub.provider;

import static com.streamx.githhub.Constants.INGESTION_INCLUDE_PATTERNS;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import com.streamx.githhub.Constants;
import com.streamx.githhub.utils.EventDataParser;
import io.cloudevents.CloudEvent;
import io.quarkiverse.githubaction.Context;
import io.quarkiverse.githubaction.Inputs;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.kohsuke.github.GHEventPayload;

public interface DataSourceProvider {

  String getName();

  ObjectMapper getMapper();

  List<CloudEvent> createPayload(Inputs inputs, Context context, GHEventPayload payload)
      throws GitHubActionException;

  default String getWorkspace(Inputs inputs, String defaultWorkspace) {
    return Optional.ofNullable(getInputString(inputs, Constants.INGESTION_WORKSPACE))
        .orElse(defaultWorkspace);
  }

  default String getInputString(Inputs inputs, String inputParam) {
    return Optional.ofNullable(inputs)
        .map(i -> i.get(inputParam))
        .filter(Optional::isPresent)
        .map(Optional::get)
        .orElse(null);
  }

  default String[] getIncludePatterns(Inputs inputs) throws JsonProcessingException {
    Optional<String> filePatternsInputOpt = inputs.get(INGESTION_INCLUDE_PATTERNS);
    if (filePatternsInputOpt.isPresent()) {
      return getMapper().readValue(filePatternsInputOpt.get(), String[].class);
    }
    return null;
  }

  default Map<String, Object> getEventData(Inputs inputs) throws GitHubActionException {
    return EventDataParser.parse(inputs);
  }

}
