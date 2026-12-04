package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.Book;
import kz.iitu.springlab.catalog.BookService;
import kz.iitu.springlab.security.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Lab 12, task 2: the web slice. Only the controller, the advice and the security chain are loaded;
 * BookService is a Mockito mock supplied with @MockitoBean.
 *
 * Security: the real SecurityConfiguration (lab 10/11 chain) is imported and requests carry a token built with the
 * jwt() post-processor. The chain is NOT switched off: the 401/403 tests below prove it is really in force.
 */
@WebMvcTest(BookRestController.class)
@Import(SecurityConfiguration.class)
class BookControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean BookService service;
    @MockitoBean JwtDecoder jwtDecoder;     // the resource-server filter needs a decoder bean; jwt() bypasses decoding

    private static RequestPostProcessor token(String scope) {
        return jwt().jwt(j -> j.claim("scope", scope));
    }

    @Test
    void existingBookIsReturnedWithTheContractedFields() throws Exception {
        given(service.findById(1L)).willReturn(Optional.of(new Book(1L, "Dune", "Frank Herbert", 1965)));

        mockMvc.perform(get("/api/books/1").with(token("books:read")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Dune"))
                .andExpect(jsonPath("$.author").value("Frank Herbert"))
                .andExpect(jsonPath("$.year").value(1965));
    }

    @Test
    void missingBookBecomes404WithAProblemDetail() throws Exception {
        given(service.findById(7L)).willReturn(Optional.empty());

        mockMvc.perform(get("/api/books/7").with(token("books:read")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Book not found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Book 7 does not exist"));
    }

    @Test
    void invalidBodyIsRejectedWith400BeforeTheServiceIsCalled() throws Exception {
        // blank title and a negative year: both violate the Bean Validation annotations on Book
        mockMvc.perform(post("/api/books").with(token("books:write"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","author":"Frank Herbert","year":-5}"""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(service);
    }

    @Test
    void requestWithoutATokenIs401() throws Exception {
        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void readScopeIsNotEnoughToWrite() throws Exception {
        mockMvc.perform(post("/api/books").with(token("books:read"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Dune","author":"Frank Herbert","year":1965}"""))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }
}
