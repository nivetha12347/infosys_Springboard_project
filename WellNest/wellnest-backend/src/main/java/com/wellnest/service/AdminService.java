package com.wellnest.service;

import com.wellnest.dto.UserProfileDTO;
import com.wellnest.repository.*;
import com.wellnest.entity.User;
import com.wellnest.entity.Role;
import com.wellnest.entity.BlogPost;
import com.wellnest.entity.BlogStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private BadgeRepository badgeRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private AvailabilityRepository availabilityRepository;

    @Autowired
    private WeeklyPlanRepository weeklyPlanRepository;

    @Autowired
    private WorkoutRepository workoutRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private NutritionAssignmentRepository nutritionAssignmentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BlogViewRepository blogViewRepository;

    @Autowired
    private BlogLikeRepository blogLikeRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private BlogReportRepository blogReportRepository;

    @Autowired
    private NutritionLogRepository nutritionLogRepository;

    @Autowired
    private WorkoutPlanRepository workoutPlanRepository;

    @Autowired
    private SleepMoodRepository sleepMoodRepository;

    @Autowired
    private BlogPostRepository blogPostRepository;

    @Autowired
    private BlogService blogService;

    public List<UserProfileDTO> getAllUsersByRole(String role) {
        try {
            Role roleEnum = Role.valueOf(role.toUpperCase());
            return userRepository.findByRole(roleEnum).stream()
                    .map(u -> userService.getProfile(u.getUsername()))
                    .collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid role value: " + role);
        }
    }

    public void deleteUser(Long id) {
        if (id == null)
            throw new IllegalArgumentException("ID must not be null");

        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        if (user.getRole() == Role.TRAINER) {
            List<User> assignedUsers = userRepository.findByAssignedTrainer(user);
            for (User u : assignedUsers) {
                u.setAssignedTrainer(null);
                userRepository.save(u);
            }
            if (user.getTrainerProfile() != null) {
                bookingRepository.deleteByTrainer(user.getTrainerProfile());
                availabilityRepository.deleteByTrainerProfile(user.getTrainerProfile());
            }
            weeklyPlanRepository.deleteByTrainer(user);
            conversationRepository.deleteByTrainer(user);
            assignmentRepository.deleteByTrainer(user);
            // nutritionAssignmentRepository is handled by weeklyPlanRepository via cascade
        } else {
            bookingRepository.deleteByUser(user);
            weeklyPlanRepository.deleteByUser(user);
            conversationRepository.deleteByUser(user);
            assignmentRepository.deleteByUser(user);
            // nutritionAssignmentRepository is handled by weeklyPlanRepository via cascade
        }

        blogViewRepository.deleteByUser(user);
        blogLikeRepository.deleteByUser(user);
        commentRepository.deleteByUser(user);
        blogReportRepository.deleteByReportedBy(user);
        nutritionLogRepository.deleteByUser(user);
        workoutRepository.deleteByUser(user);
        workoutPlanRepository.deleteByUser(user);
        badgeRepository.deleteByUser(user);
        feedbackRepository.deleteByUser(user);
        messageRepository.deleteBySender(user);
        refreshTokenRepository.deleteByUser(user);

        if (user.getUserProfile() != null) {
            sleepMoodRepository.deleteByProfile(user.getUserProfile());
        }

        List<BlogPost> posts = blogPostRepository.findByAuthor(user);
        for (com.wellnest.entity.BlogPost post : posts) {
            blogService.deletePost(post.getId(), "admin", true);
        }

        userRepository.deleteById(id);
    }

    @Transactional
    public void assignTrainer(Long userId, Long trainerId) {
        if (userId == null || trainerId == null) {
            throw new IllegalArgumentException("User ID and Trainer ID must not be null");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        User trainer = userRepository.findById(trainerId)
                .orElseThrow(() -> new RuntimeException("Trainer not found"));

        if (trainer.getRole() != Role.TRAINER) {
            throw new RuntimeException("Selected user is not a trainer");
        }

        user.setAssignedTrainer(trainer);
        userRepository.save(java.util.Objects.requireNonNull(user));
    }

    public com.wellnest.dto.AdminSummaryDTO getPlatformStats() {
        return com.wellnest.dto.AdminSummaryDTO.builder()
                .totalUsers(userRepository.countByRole(Role.USER))
                .totalTrainers(userRepository.countByRole(Role.TRAINER))
                .totalWorkoutsLogged(workoutPlanRepository.count())
                .totalNutritionLogs(nutritionLogRepository.count())
                .totalBlogs(blogPostRepository.count())
                .pendingBlogs(blogPostRepository.countByStatus(BlogStatus.PENDING))
                .totalReports(blogReportRepository.countByResolvedFalse())
                .totalBookings(bookingRepository.count())
                .userGrowth(new java.util.HashMap<>()) // Placeholder
                .averageCompliance(new java.util.HashMap<>()) // Placeholder
                .build();
    }
}
