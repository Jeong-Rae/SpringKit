package io.lyghtkit.workflow.review;

import io.lyghtkit.workflow.infra.Github;

public record DeleteReview(Github hub) {
  public String execute() throws Exception {
    return hub.gh("close", hub.number());
  }
}
