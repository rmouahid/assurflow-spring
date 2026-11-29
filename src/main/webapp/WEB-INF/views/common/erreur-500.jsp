<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Erreur inattendue"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<div class="text-center py-5">
    <p class="display-1 fw-bold text-primary">500</p>
    <h1 class="h3">Erreur inattendue</h1>
    <p class="text-muted">Une erreur est survenue de notre côté. Réessayez dans un instant ; si le problème persiste, prévenez l'équipe.</p>
    <a class="btn btn-primary" href="${ctx}/">Retour à l'accueil</a>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
