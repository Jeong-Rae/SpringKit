interface SpringDataJpaCurrentInstanceRepository extends Repository<CurrentInstanceEntity, CurrentInstanceEntity.Key> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            value =
                    """
                    INSERT INTO virtual_workspace (owner_id, stage_id)
                    VALUES (:ownerId, :stageId)
                    ON DUPLICATE KEY UPDATE owner_id = virtual_workspace.owner_id
                    """,
            nativeQuery = true)
    void upsert(@Param("ownerId") String ownerId, @Param("stageId") long stageId);
