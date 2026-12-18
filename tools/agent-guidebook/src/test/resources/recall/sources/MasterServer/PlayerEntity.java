@Entity
@DynamicUpdate
@Table(name = "player")
@Getter(AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class PlayerEntity {
    @Id
    @Column(name = "player_id")
    @Getter(AccessLevel.PUBLIC)
    private UUID id;

    @Column(unique = true)
    private String name;

    private String representativeEmail;

    private Integer experience;

    void updateExperience(Integer experience) {
        this.experience = experience;
    }
}
