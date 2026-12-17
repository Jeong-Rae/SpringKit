package io.springkit.workflow.change;

import io.springkit.workflow.infra.Github;
import io.springkit.workflow.infra.Workspace;

public record ReadyChange(Workspace workspace) {
  public String execute(String selector) throws Exception {
    var github = Github.select(workspace, selector);
    var change = github.change();
    workspace.verify(change);

    var pr = github.changePullRequest();
    pr.requireOpen();
    github.rememberPullRequest(pr);
    return github.gh("ready", pr.id());
  }
}
