package com.skillsync;

import com.skillsync.entity.*;
import com.skillsync.repository.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResumeUploadIntegrationTest {
    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("skillsync.resume.upload-dir", () -> tempUploadDir.toString());
    }

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository users;
    @Autowired StudentRepository students;
    @Autowired SkillRepository skills;
    @Autowired CareerRoleRepository careerRoles;
    @Autowired RoleSkillRequirementRepository requirements;
    @Autowired ResumeRecordRepository resumeRecords;
    @MockitoBean JavaMailSender mailSender;

    private Long roleId;
    private User studentUser;

    @BeforeEach
    void setup() {
        resumeRecords.deleteAll();
        requirements.deleteAll();
        careerRoles.deleteAll();
        skills.deleteAll();
        students.deleteAll();
        users.deleteAll();

        studentUser = new User();
        studentUser.setFullName("Rizwana Shaik");
        studentUser.setEmail("rizwana@campus.edu");
        studentUser.setPasswordHash("hashed");
        studentUser.setAccountStatus("ACTIVE");
        studentUser.setEmailVerified(true);
        studentUser = users.saveAndFlush(studentUser);

        Skill java = saveSkill("Java", "Programming");
        Skill mysql = saveSkill("MySQL", "Databases");
        Skill springBoot = saveSkill("Spring Boot", "Frameworks");

        CareerRole role = new CareerRole();
        role.setName("Java Developer");
        role.setDescription("Java backend role");
        role.setDemandLevel("High demand");
        role.setActive(true);
        role = careerRoles.saveAndFlush(role);
        roleId = role.getId();

        saveRequirement(role, java, 3, true);
        saveRequirement(role, mysql, 2, true);
        saveRequirement(role, springBoot, 2, true);
    }

    @Test
    void uploadsAndAnalyzesPdfResumeAndPersistsRecord() throws Exception {
        byte[] pdfBytes = createPdf(
                "Rizwana Shaik",
                "EDUCATION",
                "B.Tech in Computer Science - CGPA 8.7",
                "SKILLS",
                "Java, MySQL, HTML, CSS",
                "PROJECTS",
                "SkillSync Placement Tracker using Java and MySQL"
        );
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", pdfBytes);

        com.skillsync.security.AuthenticatedUser principal = new com.skillsync.security.AuthenticatedUser(studentUser);

        mockMvc.perform(multipart("/api/resume/upload")
                        .file(file)
                        .param("careerRoleId", String.valueOf(roleId))
                        .with(csrf())
                        .with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.recordId").isNumber())
                .andExpect(jsonPath("$.data.extractedSkills", hasItem("Java")))
                .andExpect(jsonPath("$.data.extractedSkills", hasItem("MySQL")))
                .andExpect(jsonPath("$.data.missingSkills[0].skillName").value("Spring Boot"))
                .andExpect(jsonPath("$.data.education", hasItem("B.Tech in Computer Science - CGPA 8.7")))
                .andExpect(jsonPath("$.data.projects", hasItem("SkillSync Placement Tracker using Java and MySQL")));

        mockMvc.perform(get("/api/resume/records").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].originalFilename").value("resume.pdf"));
    }

    @Test
    void uploadsAndAnalyzesDocxResume() throws Exception {
        byte[] docxBytes = createDocx(
                "EDUCATION",
                "B.E. Information Technology",
                "SKILLS",
                "Java, Spring Boot, MySQL",
                "CERTIFICATIONS",
                "Oracle Certified Java Programmer"
        );
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "cv.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes);

        com.skillsync.security.AuthenticatedUser principal = new com.skillsync.security.AuthenticatedUser(studentUser);

        mockMvc.perform(multipart("/api/resume/upload")
                        .file(file)
                        .param("careerRoleId", String.valueOf(roleId))
                        .with(csrf())
                        .with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coverageScore").value(100.0))
                .andExpect(jsonPath("$.data.matchedSkills", hasSize(3)))
                .andExpect(jsonPath("$.data.missingSkills", hasSize(0)))
                .andExpect(jsonPath("$.data.qualifications", hasItem("Oracle Certified Java Programmer")));
    }

    @Test
    void rejectsUnsupportedFileType() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "Java MySQL".getBytes(StandardCharsets.UTF_8));
        com.skillsync.security.AuthenticatedUser principal = new com.skillsync.security.AuthenticatedUser(studentUser);

        mockMvc.perform(multipart("/api/resume/upload")
                        .file(file)
                        .param("careerRoleId", String.valueOf(roleId))
                        .with(csrf())
                        .with(user(principal)))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false));
    }

    private Skill saveSkill(String name, String category) {
        Skill skill = new Skill();
        skill.setName(name);
        skill.setCategory(category);
        skill.setActive(true);
        return skills.saveAndFlush(skill);
    }

    private void saveRequirement(CareerRole role, Skill skill, int level, boolean core) {
        RoleSkillRequirement req = new RoleSkillRequirement();
        req.setCareerRole(role);
        req.setSkill(skill);
        req.setRequiredLevel(level);
        req.setCore(core);
        requirements.saveAndFlush(req);
    }

    private byte[] createPdf(String... lines) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 720);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -18);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createDocx(String... paragraphs) throws Exception {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("""
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                      <Default Extension="xml" ContentType="application/xml"/>
                      <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                    </Types>
                    """.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();

            zip.putNextEntry(new ZipEntry("_rels/.rels"));
            zip.write("""
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                    </Relationships>
                    """.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();

            StringBuilder body = new StringBuilder();
            for (String p : paragraphs) {
                body.append("<w:p><w:r><w:t>").append(p).append("</w:t></w:r></w:p>");
            }
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                    + "<w:body>" + body + "</w:body></w:document>").getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.finish();
            return out.toByteArray();
        }
    }
}
