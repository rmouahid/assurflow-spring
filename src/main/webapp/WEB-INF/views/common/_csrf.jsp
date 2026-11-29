<%-- Jeton CSRF de Spring Security : à inclure dans chaque formulaire POST. --%>
<input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}">
