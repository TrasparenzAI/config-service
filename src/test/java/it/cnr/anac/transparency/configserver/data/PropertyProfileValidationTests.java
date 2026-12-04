/*
 * Copyright (C) 2026 Consiglio Nazionale delle Ricerche
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as
 *     published by the Free Software Foundation, either version 3 of the
 *     License, or (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package it.cnr.anac.transparency.configserver.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Verifica della validazione del profilo delle proprietà in scrittura su /properties,
 * allineata alle regole di Spring Cloud Config Server.
 *
 * @author Cristian Lucchesi
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class PropertyProfileValidationTests {

  @Container
  @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  // Proprietà workflow.number.preserve presente nei dati iniziali, con profilo default
  private static final String PROPERTY_PATH = "/properties/6";

  @Autowired
  MockMvc mockMvc;

  private static RequestPostProcessor admin() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
  }

  private static String property(String profile) {
    return """
        {"application": "rule-service", "profile": "%s", "label": null,
         "key": "validation.test", "value": "1"}""".formatted(profile);
  }

  @ParameterizedTest
  @ValueSource(strings = {"default", "prod", "staging-2", "prod.blue", "prod_blue", "a+b", "x@y"})
  void validProfiles(String profile) {
    assertThat(PropertyProfileValidator.isValidProfile(profile)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "prod..blue", "..", "prod/blue", "prod%2Fblue", "a,b",
      "prod blue", "prod#1"})
  void invalidProfiles(String profile) {
    assertThat(PropertyProfileValidator.isValidProfile(profile)).isFalse();
  }

  @Test
  void nullProfileIsInvalid() {
    assertThat(PropertyProfileValidator.isValidProfile(null)).isFalse();
  }

  @Test
  void createWithInvalidProfileIsBadRequest() throws Exception {
    mockMvc.perform(post("/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(property("prod..blue"))
            .with(admin()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].property", is("profile")));
  }

  @Test
  void createWithValidProfileIsCreated() throws Exception {
    mockMvc.perform(post("/properties")
            .contentType(MediaType.APPLICATION_JSON)
            .content(property("staging"))
            .with(admin()))
        .andExpect(status().isCreated());
  }

  @Test
  void patchWithInvalidProfileIsBadRequestAndLeavesPropertyUnchanged() throws Exception {
    mockMvc.perform(patch(PROPERTY_PATH)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"profile\": \"prod/blue\"}")
            .with(admin()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].property", is("profile")));

    mockMvc.perform(get(PROPERTY_PATH))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.profile", is("default")));
  }
}
