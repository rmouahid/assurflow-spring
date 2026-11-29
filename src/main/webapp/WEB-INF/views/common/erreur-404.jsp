<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Page introuvable"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<div class="text-center py-5">
    <p class="display-1 fw-bold text-primary">404</p>
    <h1 class="h3">Page introuvable</h1>
    <p class="text-muted">La page demandée n'existe pas ou a été déplacée.</p>
    <a class="btn btn-primary" href="${ctx}/">Retour à l'accueil</a>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
