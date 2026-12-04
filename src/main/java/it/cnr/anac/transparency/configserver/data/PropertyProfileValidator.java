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

import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

/**
 * Verifica che il profilo di una {@link Property} sia servibile da Spring Cloud Config Server.
 *
 * <p>Dalla versione 4.3.2 il Config Server rifiuta con HTTP 400 le richieste
 * {@code /config/{application}/{profile}} con profili non validi (correzione delle
 * CVE-2026-22739 e CVE-2026-40982). Le stesse regole sono applicate qui in scrittura
 * su {@code /properties}, così una proprietà non può essere salvata con un profilo che
 * i client non potrebbero poi leggere: il profilo non può essere vuoto, può contenere
 * solo lettere, cifre e i caratteri {@code - _ . + @} e non può contenere {@code ..}.</p>
 */
public class PropertyProfileValidator implements Validator {

  static final String ALLOWED_SYMBOLS = "-_.+@";

  @Override
  public boolean supports(Class<?> clazz) {
    return Property.class.isAssignableFrom(clazz);
  }

  @Override
  public void validate(Object target, Errors errors) {
    String profile = ((Property) target).getProfile();
    if (!isValidProfile(profile)) {
      errors.rejectValue("profile", "profile.invalid",
          "Profilo non valido: non può essere vuoto, può contenere solo lettere, cifre e i "
              + "caratteri " + ALLOWED_SYMBOLS + " e non può contenere \"..\"");
    }
  }

  static boolean isValidProfile(String profile) {
    if (profile == null || profile.isBlank() || profile.contains("..")) {
      return false;
    }
    return profile.chars().allMatch(c ->
        Character.isLetterOrDigit(c) || ALLOWED_SYMBOLS.indexOf(c) >= 0);
  }
}
