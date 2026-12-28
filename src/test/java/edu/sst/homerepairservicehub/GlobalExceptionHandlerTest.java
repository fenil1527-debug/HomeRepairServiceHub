package edu.sst.homerepairservicehub;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import edu.sst.homerepairservicehub.controller.CustomerProfileController;
import edu.sst.homerepairservicehub.exception.GlobalExceptionHandler;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:foundation",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class GlobalExceptionHandlerTest {
    private MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions check(ResultActions result, int code, String path) throws Exception {
        return result.andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.errors").isMap())
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @Test
    void missingResourcesHaveNoFieldErrors() throws Exception {
        for (String path : new String[]{"/api/profiles/99999", "/api/listings/99999",
                "/api/listings/by-owner/99999", "/api/unknown"}) {
            check(mvc.perform(get(path)), 404, path).andExpect(jsonPath("$.errors").isEmpty());
        }
    }

    @Test
    void reportsDuplicateEmailAndInvalidTag() throws Exception {
        String path = "/api/profiles";
        String duplicate = """
                {"name":"Alex Rao","email":"SAM@example.test","description":"West District","tags":[]}
                """;
        check(mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(duplicate)), 409, path)
                .andExpect(jsonPath("$.errors.email").isNotEmpty());
        check(mvc.perform(get(path + "/search").param("tag", "  ")), 400, path + "/search")
                .andExpect(jsonPath("$.errors.tag").isNotEmpty());
    }

    @Test
    void bodyValidationReportsMultipleFieldsAndNestedTags() throws Exception {
        String path = "/api/listings";
        String invalid = """
                {"customerId":0,"title":"X","description":"abc","tags":[" "]}
                """;
        check(mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(invalid)), 400, path)
                .andExpect(jsonPath("$.errors.customerId").isNotEmpty())
                .andExpect(jsonPath("$.errors.title").isNotEmpty())
                .andExpect(jsonPath("$.errors.description").isNotEmpty())
                .andExpect(jsonPath("$.errors['tags[0]']").isNotEmpty());
    }

    @Test
    void invalidParametersAreNamedAndPathExcludesQueryString() throws Exception {
        check(mvc.perform(get("/api/listings?page=-1&size=101")), 400, "/api/listings")
                .andExpect(jsonPath("$.errors.page").isNotEmpty())
                .andExpect(jsonPath("$.errors.size").isNotEmpty());
        check(mvc.perform(get("/api/profiles/0")), 400, "/api/profiles/0")
                .andExpect(jsonPath("$.errors.id").isNotEmpty());
        check(mvc.perform(get("/api/listings/by-owner/abc")), 400, "/api/listings/by-owner/abc")
                .andExpect(jsonPath("$.errors.ownerId").isNotEmpty());
        check(mvc.perform(get("/api/profiles/search")), 400, "/api/profiles/search")
                .andExpect(jsonPath("$.errors.tag").isNotEmpty());
    }

    @Test
    void malformedJsonAndExplicitNullDoNotExposeParserDetails() throws Exception {
        check(mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{")),
                400, "/api/profiles").andExpect(jsonPath("$.errors").isEmpty());
        check(mvc.perform(patch("/api/profiles/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null}")), 400, "/api/profiles/1")
                .andExpect(jsonPath("$.errors.name").isNotEmpty());
        check(mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"secret-input\"}")), 400, "/api/listings")
                .andExpect(jsonPath("$.errors.customerId").isNotEmpty())
                .andExpect(content().string(not(containsString("secret-input"))));
    }

    @Test
    void frameworkErrorsPreserveStatusAndAllowedMethods() throws Exception {
        check(mvc.perform(delete("/api/profiles")), 405, "/api/profiles")
                .andExpect(header().string("Allow", containsString("GET")));
        check(mvc.perform(post("/api/listings").contentType(MediaType.TEXT_PLAIN).content("test")),
                415, "/api/listings");
        check(mvc.perform(get("/api/profiles").accept(MediaType.APPLICATION_XML)), 406, "/api/profiles");
    }

    private MockMvc simulateFailure(RuntimeException failure) {
        var service = mock(CustomerProfileService.class);
        when(service.findById(1L)).thenThrow(failure);
        return MockMvcBuilders.standaloneSetup(new CustomerProfileController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void constraintViolationsIncludeParameterNames() throws Exception {
        record Input(@Positive int size) {}
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(new Input(0));
            var client = simulateFailure(new ConstraintViolationException(violations));
            check(client.perform(get("/api/profiles/1")), 400, "/api/profiles/1")
                    .andExpect(jsonPath("$.errors.size").isNotEmpty());
        }
    }

    @Test
    void unexpectedFailureHidesInternalDetails() throws Exception {
        var client = simulateFailure(new IllegalStateException("private diagnostic"));
        check(client.perform(get("/api/profiles/1")), 500, "/api/profiles/1")
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(content().string(not(containsString("private diagnostic"))));
    }
}
