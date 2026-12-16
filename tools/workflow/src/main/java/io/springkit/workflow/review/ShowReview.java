package io.springkit.workflow.review;

import io.springkit.workflow.infra.Github;

public record ShowReview(Github hub) {
  public String execute() throws Exception {
    var p = hub.pr();
    var id = p.get("number").getAsString();
    return p
        + "\n"
        + hub.gh("view", id, "--json", "statusCheckRollup,reviews,comments,reviewDecision")
        + "\n"
        + hub.api("pulls/" + id + "/comments", "--paginate")
        + "\n"
        + hub.gh("diff", id);
  }
}
