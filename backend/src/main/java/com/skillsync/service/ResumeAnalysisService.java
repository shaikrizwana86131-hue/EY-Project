package com.skillsync.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.dto.learning.LearningResourceResponse;
import com.skillsync.dto.resume.ResumeAnalysisRequest;
import com.skillsync.dto.resume.ResumeAnalysisResponse;
import com.skillsync.dto.resume.ResumeSkillMatch;
import com.skillsync.dto.resume.ResumeUploadResponse;
import com.skillsync.entity.*;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.*;
import opennlp.tools.tokenize.SimpleTokenizer;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ResumeAnalysisService {
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final int MAX_EXTRACTED_CHARS = 200_000;
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};
    private static final TypeReference<List<ResumeSkillMatch>> MATCH_LIST = new TypeReference<>() {};

    private static final Map<String, List<String>> SKILL_ALIASES = Map.ofEntries(
            Map.entry("javascript", List.of("javascript", "js", "ecmascript")),
            Map.entry("html/css", List.of("html/css", "html", "html5", "css", "css3")),
            Map.entry("react", List.of("react", "reactjs", "react.js")),
            Map.entry("node.js", List.of("node.js", "nodejs", "node")),
            Map.entry("spring boot", List.of("spring boot", "springboot", "spring")),
            Map.entry("rest apis", List.of("rest apis", "rest api", "restful", "rest")),
            Map.entry("data structures and algorithms", List.of("data structures and algorithms", "data structures", "algorithms", "dsa")),
            Map.entry("machine learning", List.of("machine learning", "ml", "scikit-learn", "tensorflow")),
            Map.entry("sql", List.of("sql", "mysql", "postgresql", "postgres", "rdbms")),
            Map.entry("mysql", List.of("mysql")),
            Map.entry("data visualization", List.of("data visualization", "tableau", "power bi", "matplotlib")),
            Map.entry("problem solving", List.of("problem solving", "problem-solving"))
    );

    private final CareerRoleRepository careerRoles;
    private final RoleSkillRequirementRepository requirements;
    private final SkillRepository skills;
    private final LearningResourceRepository resources;
    private final StudentCareerPreferenceRepository preferences;
    private final ResumeRecordRepository resumeRecords;
    private final StudentProfileService profiles;
    private final ObjectMapper objectMapper;
    private final Path uploadRoot;
    private final Tika tika;

    public ResumeAnalysisService(
            CareerRoleRepository careerRoles,
            RoleSkillRequirementRepository requirements) {
        this(careerRoles, requirements, null, null, null, null, null, new ObjectMapper(), "uploads/resumes");
    }

    @Autowired
    public ResumeAnalysisService(
            CareerRoleRepository careerRoles,
            RoleSkillRequirementRepository requirements,
            SkillRepository skills,
            LearningResourceRepository resources,
            StudentCareerPreferenceRepository preferences,
            ResumeRecordRepository resumeRecords,
            StudentProfileService profiles,
            ObjectMapper objectMapper,
            @Value("${skillsync.resume.upload-dir:uploads/resumes}") String uploadDir) {
        this.careerRoles = careerRoles;
        this.requirements = requirements;
        this.skills = skills;
        this.resources = resources;
        this.preferences = preferences;
        this.resumeRecords = resumeRecords;
        this.profiles = profiles;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
        String resolvedDir = (uploadDir == null || uploadDir.isBlank()) ? "uploads/resumes" : uploadDir;
        this.uploadRoot = Path.of(resolvedDir).toAbsolutePath().normalize();
        this.tika = new Tika();
        this.tika.setMaxStringLength(MAX_EXTRACTED_CHARS);
    }

    @Transactional(readOnly = true)
    public ResumeAnalysisResponse analyze(ResumeAnalysisRequest request) {
        CareerRole role = careerRoles.findById(request.careerRoleId())
                .filter(careerRole -> Boolean.TRUE.equals(careerRole.getActive()))
                .orElseThrow(() -> new SkillSyncException("Career role was not found.", HttpStatus.NOT_FOUND));
        List<RoleSkillRequirement> roleRequirements = requirements.findByCareerRoleId(role.getId()).stream()
                .filter(requirement -> Boolean.TRUE.equals(requirement.getSkill().getActive()))
                .toList();
        if (roleRequirements.isEmpty()) {
            throw new SkillSyncException(
                    "This career role has no configured skill requirements.", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        String resumeText = request.resumeText();
        List<ResumeSkillMatch> matched = new ArrayList<>();
        List<ResumeSkillMatch> missing = new ArrayList<>();
        int totalWeight = 0;
        int matchedWeight = 0;
        for (RoleSkillRequirement requirement : roleRequirements) {
            ResumeSkillMatch item = new ResumeSkillMatch(
                    requirement.getSkill().getId(),
                    requirement.getSkill().getName(),
                    requirement.getSkill().getCategory(),
                    requirement.getRequiredLevel(),
                    Boolean.TRUE.equals(requirement.getCore()));
            int weight = Boolean.TRUE.equals(requirement.getCore()) ? 2 : 1;
            totalWeight += weight;
            if (matchesSkill(resumeText, requirement.getSkill().getName())) {
                matched.add(item);
                matchedWeight += weight;
            } else {
                missing.add(item);
            }
        }

        BigDecimal coverage = BigDecimal.valueOf(matchedWeight * 100.0 / totalWeight)
                .setScale(2, RoundingMode.HALF_UP);
        return new ResumeAnalysisResponse(
                role.getId(),
                role.getName(),
                coverage,
                List.copyOf(matched),
                List.copyOf(missing),
                "Keyword matching only; this does not assess proficiency, verify claims, or provide an AI-generated review. "
                        + "Resume text is analyzed for role skill matching and may be stored when uploaded.");
    }

    @Transactional
    public ResumeUploadResponse uploadAndAnalyze(
            String email, String accountName, Long careerRoleId, MultipartFile file) {
        validateFilePresenceAndSize(file);
        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        String extension = extractSupportedExtension(originalFilename);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new SkillSyncException("Could not read uploaded resume bytes.", HttpStatus.BAD_REQUEST);
        }

        String detectedType = detectAndValidateMime(bytes, originalFilename, extension);
        String extractedText = extractTextWithTika(bytes);
        if (extractedText.isBlank()) {
            throw new SkillSyncException(
                    "The uploaded resume contains no readable text.", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        Student student = profiles.findOrCreateStudent(email, accountName);
        CareerRole role = resolveCareerRole(student.getId(), careerRoleId);
        List<RoleSkillRequirement> roleRequirements = requirements.findByCareerRoleId(role.getId()).stream()
                .filter(requirement -> Boolean.TRUE.equals(requirement.getSkill().getActive()))
                .toList();
        if (roleRequirements.isEmpty()) {
            throw new SkillSyncException(
                    "This career role has no configured skill requirements.", HttpStatus.UNPROCESSABLE_ENTITY);
        }

        Path storedPath = storeFileSecurely(bytes, extension);

        Set<String> tokenSet = tokenizeWithOpenNlp(extractedText);
        List<String> extractedSkills = extractCatalogSkills(extractedText, tokenSet);
        ParsedSections sections = parseSections(extractedText);

        List<ResumeSkillMatch> matched = new ArrayList<>();
        List<ResumeSkillMatch> missing = new ArrayList<>();
        int totalWeight = 0;
        int matchedWeight = 0;
        for (RoleSkillRequirement requirement : roleRequirements) {
            ResumeSkillMatch item = new ResumeSkillMatch(
                    requirement.getSkill().getId(),
                    requirement.getSkill().getName(),
                    requirement.getSkill().getCategory(),
                    requirement.getRequiredLevel(),
                    Boolean.TRUE.equals(requirement.getCore()));
            int weight = Boolean.TRUE.equals(requirement.getCore()) ? 2 : 1;
            totalWeight += weight;
            if (matchesSkill(extractedText, requirement.getSkill().getName())
                    || extractedSkills.stream().anyMatch(s -> s.equalsIgnoreCase(requirement.getSkill().getName()))) {
                matched.add(item);
                matchedWeight += weight;
            } else {
                missing.add(item);
            }
        }

        BigDecimal coverage = BigDecimal.valueOf(matchedWeight * 100.0 / totalWeight)
                .setScale(2, RoundingMode.HALF_UP);
        List<LearningResourceResponse> recommendedResources = findRecommendedResources(missing);
        String summary = buildSummary(role.getName(), coverage, extractedSkills.size(), matched.size(), missing.size());

        ResumeRecord record = new ResumeRecord();
        record.setStudent(student);
        record.setCareerRole(role);
        record.setOriginalFilename(originalFilename);
        record.setStoredFilename(storedPath.getFileName().toString());
        record.setContentType(detectedType);
        record.setFileSizeBytes((long) bytes.length);
        record.setStoragePath(storedPath.toString());
        record.setExtractedText(extractedText);
        record.setExtractedSkillsJson(writeJson(extractedSkills));
        record.setEducationJson(writeJson(sections.education()));
        record.setQualificationsJson(writeJson(sections.qualifications()));
        record.setProjectsJson(writeJson(sections.projects()));
        record.setMatchedSkillsJson(writeJson(matched));
        record.setMissingSkillsJson(writeJson(missing));
        record.setCoverageScore(coverage);
        record.setAnalysisSummary(summary);
        ResumeRecord saved = resumeRecords.save(record);

        return toUploadResponse(saved, recommendedResources);
    }

    @Transactional(readOnly = true)
    public List<ResumeUploadResponse> getMyRecords(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        return resumeRecords.findByStudentIdOrderByAnalyzedAtDesc(student.getId()).stream()
                .map(record -> {
                    List<ResumeSkillMatch> missing = readJson(record.getMissingSkillsJson(), MATCH_LIST);
                    return toUploadResponse(record, findRecommendedResources(missing));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeUploadResponse getRecord(String email, String accountName, Long recordId) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        ResumeRecord record = resumeRecords.findByIdAndStudentId(recordId, student.getId())
                .orElseThrow(() -> new SkillSyncException("Resume analysis record was not found.", HttpStatus.NOT_FOUND));
        List<ResumeSkillMatch> missing = readJson(record.getMissingSkillsJson(), MATCH_LIST);
        return toUploadResponse(record, findRecommendedResources(missing));
    }

    private void validateFilePresenceAndSize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new SkillSyncException("Please choose a PDF or DOCX resume file to upload.", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new SkillSyncException("Resume file must be 10 MB or smaller.", HttpStatus.PAYLOAD_TOO_LARGE);
        }
    }

    private String sanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new SkillSyncException("Resume filename is missing.", HttpStatus.BAD_REQUEST);
        }
        String name = Path.of(rawFilename).getFileName().toString().trim();
        return name.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String extractSupportedExtension(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            return ".pdf";
        }
        if (lower.endsWith(".docx")) {
            return ".docx";
        }
        throw new SkillSyncException(
                "Only PDF (.pdf) and Word (.docx) resume files are supported.", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    private String detectAndValidateMime(byte[] bytes, String filename, String extension) {
        String detected = tika.detect(bytes, filename);
        String lower = detected == null ? "" : detected.toLowerCase(Locale.ROOT);
        if (".pdf".equals(extension) && lower.contains("pdf")) {
            return "application/pdf";
        }
        if (".docx".equals(extension) && (lower.contains("wordprocessingml") || lower.contains("ooxml") || lower.contains("zip"))) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        throw new SkillSyncException(
                "The uploaded file content does not match a valid PDF or DOCX document.",
                HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    private String extractTextWithTika(byte[] bytes) {
        try {
            String text = tika.parseToString(new ByteArrayInputStream(bytes));
            if (text == null) {
                return "";
            }
            String trimmed = text.replace("\r\n", "\n").trim();
            return trimmed.length() > MAX_EXTRACTED_CHARS ? trimmed.substring(0, MAX_EXTRACTED_CHARS) : trimmed;
        } catch (IOException | TikaException exception) {
            throw new SkillSyncException(
                    "Unable to extract readable text from the resume file.", HttpStatus.BAD_REQUEST);
        }
    }

    private Path storeFileSecurely(byte[] bytes, String extension) {
        try {
            Files.createDirectories(uploadRoot);
            String storedFilename = UUID.randomUUID() + extension;
            Path target = uploadRoot.resolve(storedFilename).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new SkillSyncException("Invalid resume storage path.", HttpStatus.BAD_REQUEST);
            }
            Files.write(target, bytes);
            return target;
        } catch (IOException exception) {
            throw new SkillSyncException("Could not store the uploaded resume file.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private CareerRole resolveCareerRole(Long studentId, Long careerRoleId) {
        if (careerRoleId != null) {
            return careerRoles.findById(careerRoleId)
                    .filter(role -> Boolean.TRUE.equals(role.getActive()))
                    .orElseThrow(() -> new SkillSyncException("Selected career role was not found.", HttpStatus.NOT_FOUND));
        }
        if (preferences != null) {
            List<StudentCareerPreference> preferred = preferences.findByStudentIdOrderByPriorityOrderAsc(studentId);
            if (!preferred.isEmpty() && Boolean.TRUE.equals(preferred.getFirst().getCareerRole().getActive())) {
                return preferred.getFirst().getCareerRole();
            }
        }
        return careerRoles.findByActiveTrueOrderByNameAsc().stream()
                .findFirst()
                .orElseThrow(() -> new SkillSyncException("No active career roles are configured.", HttpStatus.NOT_FOUND));
    }

    private Set<String> tokenizeWithOpenNlp(String text) {
        String[] tokens = SimpleTokenizer.INSTANCE.tokenize(text);
        Set<String> normalized = new HashSet<>();
        for (String token : tokens) {
            normalized.add(token.toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    private List<String> extractCatalogSkills(String resumeText, Set<String> tokenSet) {
        if (skills == null) {
            return List.of();
        }
        List<Skill> activeSkills = skills.searchActive(null, null);
        List<String> found = new ArrayList<>();
        for (Skill skill : activeSkills) {
            String skillName = skill.getName();
            if (matchesSkill(resumeText, skillName) || matchesAliasTokens(skillName, tokenSet)) {
                found.add(skillName);
            }
        }
        return found;
    }

    private boolean matchesAliasTokens(String skillName, Set<String> tokenSet) {
        List<String> aliases = SKILL_ALIASES.get(skillName.toLowerCase(Locale.ROOT));
        if (aliases == null) {
            return false;
        }
        for (String alias : aliases) {
            if (!alias.contains(" ") && tokenSet.contains(alias.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesSkill(String resumeText, String skillName) {
        if (containsWholePhrase(resumeText, skillName)) {
            return true;
        }
        List<String> aliases = SKILL_ALIASES.get(skillName.toLowerCase(Locale.ROOT));
        if (aliases != null) {
            for (String alias : aliases) {
                if (containsWholePhrase(resumeText, alias)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean containsWholePhrase(String resumeText, String phrase) {
        Pattern pattern = Pattern.compile(
                "(?<![\\p{L}\\p{N}_])" + Pattern.quote(phrase) + "(?![\\p{L}\\p{N}_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        return pattern.matcher(resumeText).find();
    }

    private ParsedSections parseSections(String text) {
        List<String> education = new ArrayList<>();
        List<String> qualifications = new ArrayList<>();
        List<String> projects = new ArrayList<>();

        String currentSection = "";
        for (String rawLine : text.split("\\R")) {
            String line = rawLine.replaceAll("^[\\u2022\\-*•·]+\\s*", "").trim();
            if (line.isEmpty()) {
                continue;
            }
            String headerCandidate = line.replaceAll("[:\\-|]+$", "").trim().toLowerCase(Locale.ROOT);
            if (line.length() <= 45 && isSectionHeader(headerCandidate)) {
                currentSection = classifySection(headerCandidate);
                continue;
            }

            if ("EDUCATION".equals(currentSection)) {
                addLimited(education, line, 6);
            } else if ("QUALIFICATIONS".equals(currentSection)) {
                addLimited(qualifications, line, 6);
            } else if ("PROJECTS".equals(currentSection)) {
                addLimited(projects, line, 8);
            } else {
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.matches(".*\\b(b\\.tech|b\\.e\\.?|m\\.tech|bca|mca|b\\.sc|m\\.sc|bachelor|master|university|cgpa|gpa)\\b.*")) {
                    addLimited(education, line, 6);
                } else if (lower.matches(".*\\b(certified|certification|certificate|aws certified|oracle certified|coursera|udemy|nptel)\\b.*")) {
                    addLimited(qualifications, line, 6);
                }
            }
        }
        return new ParsedSections(List.copyOf(education), List.copyOf(qualifications), List.copyOf(projects));
    }

    private boolean isSectionHeader(String candidate) {
        return candidate.matches("^(education|academic( background| details| qualifications)?|qualifications?|certifications?|licenses? & certifications?|achievements?|honors?|projects?|academic projects?|personal projects?|key projects?|experience|work experience|internships?|skills|technical skills|summary|objective|profile)$");
    }

    private String classifySection(String candidate) {
        if (candidate.contains("education") || candidate.contains("academic")) {
            return "EDUCATION";
        }
        if (candidate.contains("qualification") || candidate.contains("certif")
                || candidate.contains("achievement") || candidate.contains("honor")) {
            return "QUALIFICATIONS";
        }
        if (candidate.contains("project")) {
            return "PROJECTS";
        }
        return "OTHER";
    }

    private void addLimited(List<String> target, String value, int limit) {
        if (target.size() < limit && !target.contains(value)) {
            target.add(value.length() > 220 ? value.substring(0, 220) + "..." : value);
        }
    }

    private List<LearningResourceResponse> findRecommendedResources(List<ResumeSkillMatch> missing) {
        if (resources == null || missing.isEmpty()) {
            return List.of();
        }
        Map<Long, LearningResourceResponse> unique = new LinkedHashMap<>();
        for (ResumeSkillMatch skill : missing) {
            for (LearningResource resource : resources.findBySkillIdAndActiveTrueOrderByTitleAsc(skill.skillId())) {
                unique.putIfAbsent(resource.getId(), new LearningResourceResponse(
                        resource.getId(),
                        resource.getTitle(),
                        resource.getProvider(),
                        resource.getUrl(),
                        resource.getResourceType(),
                        resource.getDifficulty(),
                        resource.getDurationMinutes()));
                if (unique.size() >= 6) {
                    return List.copyOf(unique.values());
                }
            }
        }
        return List.copyOf(unique.values());
    }

    private String buildSummary(String roleName, BigDecimal coverage, int extractedCount, int matchedCount, int missingCount) {
        return String.format(
                "Extracted %d technical skills from resume. Matched %d required skills for %s (%s%% weighted coverage) with %d missing skills.",
                extractedCount, matchedCount, roleName, coverage, missingCount);
    }

    private ResumeUploadResponse toUploadResponse(
            ResumeRecord record, List<LearningResourceResponse> recommendedResources) {
        return new ResumeUploadResponse(
                record.getId(),
                record.getOriginalFilename(),
                record.getContentType(),
                record.getFileSizeBytes(),
                record.getCareerRole() != null ? record.getCareerRole().getId() : null,
                record.getCareerRole() != null ? record.getCareerRole().getName() : null,
                record.getCoverageScore(),
                readJson(record.getExtractedSkillsJson(), STRING_LIST),
                readJson(record.getEducationJson(), STRING_LIST),
                readJson(record.getQualificationsJson(), STRING_LIST),
                readJson(record.getProjectsJson(), STRING_LIST),
                readJson(record.getMatchedSkillsJson(), MATCH_LIST),
                readJson(record.getMissingSkillsJson(), MATCH_LIST),
                recommendedResources,
                record.getAnalysisSummary(),
                record.getAnalyzedAt());
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize resume analysis data.", exception);
        }
    }

    private <T> List<T> readJson(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            return List.of();
        }
    }

    private record ParsedSections(List<String> education, List<String> qualifications, List<String> projects) {
    }
}
