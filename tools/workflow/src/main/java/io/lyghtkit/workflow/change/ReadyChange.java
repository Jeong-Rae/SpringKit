package io.lyghtkit.workflow.change;

import io.lyghtkit.workflow.infra.Github;
import io.lyghtkit.workflow.infra.Workspace;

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
