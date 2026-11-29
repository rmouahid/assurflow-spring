<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Accueil"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<div class="py-5 text-center">
    <h1 class="display-5 fw-bold">AssurFlow</h1>
    <p class="lead">Gérez vos contrats d'assurance, déclarez et suivez vos sinistres, consultez vos paiements.</p>
    <c:if test="${empty sessionScope.utilisateur}">
        <div class="d-flex gap-2 justify-content-center">
            <a class="btn btn-primary btn-lg" href="${ctx}/connexion">Se connecter</a>
            <a class="btn btn-outline-primary btn-lg" href="${ctx}/inscription">Créer un compte</a>
        </div>
    </c:if>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
