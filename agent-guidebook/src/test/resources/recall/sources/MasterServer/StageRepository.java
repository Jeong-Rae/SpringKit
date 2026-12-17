@Repository
public interface StageRepository extends JpaRepository<Stage, Long> {
    Page<Stage> findByStageGroup(StageGroupType stageGroup, Pageable pageable);
