@OneToMany(mappedBy = "stage")
private Set<CompletedStage> completedStages = new HashSet<>();
