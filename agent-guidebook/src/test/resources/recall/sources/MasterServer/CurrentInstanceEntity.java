@Entity
@Table(name = "virtual_workspace")
@IdClass(CurrentInstanceEntity.Key.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CurrentInstanceEntity {
    @Id
    @Column(length = 36)
    private String ownerId;

    @Id
    private long stageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_instance_id")
    private VirtualWorkspaceInstanceEntity currentInstance;

    @EqualsAndHashCode
    @NoArgsConstructor
    public static class Key implements Serializable {
        private String ownerId;
        private long stageId;
    }
}
