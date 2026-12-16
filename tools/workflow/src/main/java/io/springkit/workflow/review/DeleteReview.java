package io.springkit.workflow.review;

import io.springkit.workflow.infra.Github;

public record DeleteReview(Github hub) {
  public String execute() throws Exception {
    return hub.gh("close", hub.number());
  }
}
