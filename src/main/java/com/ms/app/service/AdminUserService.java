package com.ms.app.service;

import com.ms.app.dto.ArtistRequestDTO;
import com.ms.app.dto.ArtistRequestDecisionDTO;
import com.ms.app.dto.ArtistRequestSubmissionDTO;
import com.ms.app.dto.UserAdminDTO;
import com.ms.app.model.Artist;
import com.ms.app.model.ArtistRequest;
import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.ArtistRequestRepository;
import com.ms.app.repository.RoleRepository;
import com.ms.app.repository.UserRoleRepository;
import com.ms.app.repository.UsersRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AdminUserService {
    private static final int PAGE_SIZE = 10;
    private static final String PENDING = "PENDING";

    private final UsersRepository usersRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final ArtistRequestRepository artistRequestRepository;
    private final ArtistRepository artistRepository;
    private final AdminAuditLogService auditLogService;

    public AdminUserService(UsersRepository usersRepository,
                            UserRoleRepository userRoleRepository,
                            RoleRepository roleRepository,
                            ArtistRequestRepository artistRequestRepository,
                            ArtistRepository artistRepository,
                            AdminAuditLogService auditLogService) {
        this.usersRepository = usersRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.artistRequestRepository = artistRequestRepository;
        this.artistRepository = artistRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<UserAdminDTO> listUsers(int page, String sort, String direction, String role, String query) {
        Pageable pageable = PageRequest.of(validatePage(page), PAGE_SIZE,
                Sort.by(parseDirection(direction), parseUserSort(sort)));
        String normalizedRole = normalizeRole(role);
        String normalizedQuery = query == null || query.isBlank() ? "" : query.trim();
        return usersRepository.findAdminUsers(normalizedQuery, normalizedRole, pageable)
                .map(this::toAdminUser);
    }

    @Transactional(readOnly = true)
    public UserAdminDTO getUserProfile(Long id) {
        User user = usersRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return toAdminUser(user);
    }

    @Transactional(readOnly = true)
    public Page<ArtistRequestDTO> listArtistRequests(int page, String status) {
        Pageable pageable = PageRequest.of(validatePage(page), PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt"));
        String normalizedStatus = normalizeRequestStatus(status);
        Page<ArtistRequest> requests = "ALL".equals(normalizedStatus)
                ? artistRequestRepository.findAll(pageable)
                : artistRequestRepository.findByStatus(normalizedStatus, pageable);
        return requests.map(this::toArtistRequestDTO);
    }

    @Transactional
    public ArtistRequestDTO submitArtistRequest(User user, ArtistRequestSubmissionDTO input) {
        if (userRoleRepository.findRoleNamesByUserId(user.getId()).stream()
                .anyMatch(role -> "ARTIST".equalsIgnoreCase(role))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already an artist");
        }
        if (artistRequestRepository.existsByUser_IdAndStatus(user.getId(), PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending artist request already exists");
        }

        String name = input.getName() == null || input.getName().isBlank()
                ? (user.getDisplayname() == null || user.getDisplayname().isBlank()
                    ? user.getUsername() : user.getDisplayname())
                : input.getName().trim();
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Artist name is required");
        }

        ArtistRequest request = new ArtistRequest();
        request.setUser(user);
        request.setName(name);
        request.setBio(input.getBio());
        request.setStatus(PENDING);
        request.setCreatedAt(LocalDateTime.now());
        return toArtistRequestDTO(artistRequestRepository.save(request));
    }

    @Transactional
    public ArtistRequestDTO approveArtistRequest(Long id) {
        ArtistRequest request = findPendingRequestForUpdate(id);
        User user = request.getUser();

        Role artistRole = roleRepository.findByName("ARTIST")
                .orElseThrow(() -> new IllegalStateException("ARTIST role is missing; apply the database migration"));
        if (!userRoleRepository.existsByUserAndRole(user, artistRole)) {
            UserRole assignment = new UserRole();
            assignment.setUser(user);
            assignment.setRole(artistRole);
            userRoleRepository.save(assignment);
        }

        Artist artist = artistRepository.findFirstByUserIdOrderByIdAsc(user.getId())
                .orElseGet(Artist::new);
        artist.setUserId(user.getId());
        artist.setName(request.getName());
        artist.setBio(request.getBio());
        artist.setAvatarUrl(user.getAvatarUrl());
        artist.setIsVerified(true);
        if (artist.getCreatedAt() == null) {
            artist.setCreatedAt(LocalDateTime.now());
        }
        artistRepository.save(artist);

        request.setStatus("APPROVED");
        request.setResolvedAt(LocalDateTime.now());
        request.setResolutionNote(null);
        ArtistRequest saved = artistRequestRepository.save(request);
        auditLogService.record("ARTIST_REQUEST_APPROVED", "ARTIST_REQUEST", saved.getId());
        return toArtistRequestDTO(saved);
    }

    @Transactional
    public ArtistRequestDTO declineArtistRequest(Long id, ArtistRequestDecisionDTO decision) {
        ArtistRequest request = findPendingRequestForUpdate(id);
        request.setStatus("DECLINED");
        request.setResolvedAt(LocalDateTime.now());
        request.setResolutionNote(decision.getReason().trim());
        ArtistRequest saved = artistRequestRepository.save(request);
        auditLogService.record("ARTIST_REQUEST_DECLINED", "ARTIST_REQUEST", saved.getId());
        return toArtistRequestDTO(saved);
    }

    private ArtistRequest findPendingRequestForUpdate(Long id) {
        ArtistRequest request = artistRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artist request not found"));
        if (!PENDING.equals(request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Artist request has already been reviewed");
        }
        return request;
    }

    private int validatePage(int page) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page index must not be negative");
        }
        return page;
    }

    private Sort.Direction parseDirection(String direction) {
        if ("asc".equalsIgnoreCase(direction)) {
            return Sort.Direction.ASC;
        }
        if ("desc".equalsIgnoreCase(direction)) {
            return Sort.Direction.DESC;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Direction must be asc or desc");
    }

    private String parseUserSort(String sort) {
        if ("name".equalsIgnoreCase(sort)) {
            return "displayname";
        }
        if ("created".equalsIgnoreCase(sort) || "createdAt".equalsIgnoreCase(sort)) {
            return "createdAt";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sort must be name or created");
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank() || "all".equalsIgnoreCase(role)) {
            return "";
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("USER") && !normalized.equals("ARTIST") && !normalized.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown user role");
        }
        return normalized;
    }

    private String normalizeRequestStatus(String status) {
        String normalized = status == null || status.isBlank()
                ? PENDING : status.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals(PENDING) && !normalized.equals("APPROVED")
                && !normalized.equals("DECLINED") && !normalized.equals("ALL")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown artist request status");
        }
        return normalized;
    }

    private UserAdminDTO toAdminUser(User user) {
        UserAdminDTO dto = new UserAdminDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setDisplayname(user.getDisplayname());
        dto.setAvatarUrl(user.getAvatarUrl());
        dto.setStatus(user.getStatus());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setRoles(userRoleRepository.findRoleNamesByUserId(user.getId()));
        return dto;
    }

    private ArtistRequestDTO toArtistRequestDTO(ArtistRequest request) {
        ArtistRequestDTO dto = new ArtistRequestDTO();
        dto.setId(request.getId());
        dto.setUserId(request.getUser().getId());
        dto.setName(request.getName());
        dto.setEmail(request.getUser().getEmail());
        dto.setDisplayname(request.getUser().getDisplayname());
        dto.setBio(request.getBio());
        dto.setStatus(request.getStatus());
        dto.setCreatedAt(request.getCreatedAt());
        dto.setResolvedAt(request.getResolvedAt());
        dto.setResolutionNote(request.getResolutionNote());
        return dto;
    }
}
