<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Accès refusé"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<div class="text-center py-5">
    <p class="display-1 fw-bold text-primary">403</p>
    <h1 class="h3">Accès refusé</h1>
    <p class="text-muted">Vous n'avez pas les droits nécessaires pour afficher cette page.</p>
    <a class="btn btn-primary" href="${ctx}/">Retour à l'accueil</a>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
