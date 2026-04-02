package com.streamx.ingestion;

import com.streamx.exception.GitHubActionException;
import io.cloudevents.CloudEvent;

public interface IngestionPayload {

  CloudEvent resolve() throws GitHubActionException;

}
