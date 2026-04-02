package com.streamx.githhub.provider;

import static com.streamx.i18n.MessageProvider.msg;

import com.streamx.exception.MissingRequiredInputException;
import io.quarkiverse.githubaction.Inputs;
import java.util.Optional;

public abstract class AbstractSourceProvider implements DataSourceProvider {

  protected void assertProviderRequiredInputParameters(Inputs inputs, String... inputNames)
      throws MissingRequiredInputException {
    for (String inputName : inputNames) {
      Optional<String> inputOpt = inputs.get(inputName);
      if (inputOpt.isEmpty()) {
        throw new MissingRequiredInputException(
            msg.providerMissingRequiredInput(inputName));
      }
    }
  }

}
