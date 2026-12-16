package io.springkit.workflow.review;

import io.springkit.workflow.infra.Github;
import java.util.*;

public record UpdateReview(Github hub) {
  public String execute(String text, String file) throws Exception {
    var id = hub.number();
    var args = new ArrayList<>(List.of("edit", id));
    if (text != null) args.addAll(List.of("--title", hub.title(text)));
    if (file != null) args.addAll(List.of("--body", hub.description(file)));
    hub.push();
    if (args.size() > 2) hub.gh(args.toArray(String[]::new));
    return new ShowReview(hub).execute();
  }
}
