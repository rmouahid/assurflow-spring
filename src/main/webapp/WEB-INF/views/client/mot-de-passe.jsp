<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Changer mon mot de passe"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
  « Changer mon mot de passe ». La validation est faite par MotDePasseValidator et
  CompteService : la page affiche ${erreurs.<champ>} sous le champ concerné. Les mots de
  passe ne sont jamais réaffichés : les champs n'ont pas d'attribut value.
--%>
<div class="row justify-content-center">
  <div class="col-lg-6">
    <h1 class="h3 mb-4">Changer mon mot de passe</h1>

    <form method="post" action="${ctx}/client/profil/mot-de-passe">
      <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

      <div class="mb-3">
        <label for="ancien" class="form-label">Ancien mot de passe</label>
        <input type="password" id="ancien" name="ancien" required autocomplete="current-password"
               class="form-control ${not empty erreurs.ancien ? 'is-invalid' : ''}">
        <c:if test="${not empty erreurs.ancien}">
          <div class="invalid-feedback"><c:out value="${erreurs.ancien}"/></div>
        </c:if>
      </div>

      <div class="mb-3">
        <label for="nouveau" class="form-label">Nouveau mot de passe</label>
        <input type="password" id="nouveau" name="nouveau" required minlength="8" autocomplete="new-password"
               aria-describedby="aideNouveau"
               class="form-control ${not empty erreurs.nouveau ? 'is-invalid' : ''}">
        <div id="aideNouveau" class="form-text">Au moins 8 caractères, dont une lettre et un chiffre.</div>
        <c:if test="${not empty erreurs.nouveau}">
          <div class="invalid-feedback"><c:out value="${erreurs.nouveau}"/></div>
        </c:if>
      </div>

      <div class="mb-4">
        <label for="confirmation" class="form-label">Confirmation du nouveau mot de passe</label>
        <input type="password" id="confirmation" name="confirmation" required autocomplete="new-password"
               class="form-control ${not empty erreurs.confirmation ? 'is-invalid' : ''}">
        <c:if test="${not empty erreurs.confirmation}">
          <div class="invalid-feedback"><c:out value="${erreurs.confirmation}"/></div>
        </c:if>
      </div>

      <div class="d-flex align-items-center gap-3">
        <button type="submit" class="btn btn-primary">Changer le mot de passe</button>
        <a href="${ctx}/client/profil">Annuler</a>
      </div>
    </form>
  </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
