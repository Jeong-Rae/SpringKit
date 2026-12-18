@Service
@RequiredArgsConstructor
public class StageManagementServiceImpl implements StageManagementService {
    private final StageRepository stageRepository;
    private final QuestionRepository questionRepository;
    private final CompletedStageRepository completedStageRepository;

    private final LabAssignmentService labAssignmentService;
    private final PlayerQuery playerQuery;
    private final PlayerCommands playerCommands;
