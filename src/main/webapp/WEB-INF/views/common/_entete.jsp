<%--
    En-tête commun à toutes les pages : <head>, barre de navigation selon le rôle,
    ouverture de <main> et message flash.

    Convention d'usage, dans chaque page :

        <%@ page contentType="text/html;charset=UTF-8" %>
        <%@ taglib prefix="c" uri="jakarta.tags.core" %>
        <c:set var="titre" value="Mes contrats"/>
        <%@ include file="/WEB-INF/views/common/_entete.jsp" %>
            … contenu de la page …
        <%@ include file="/WEB-INF/views/common/_pied.jsp" %>

    Tout texte dynamique s'affiche avec <c:out> ou ${fn:escapeXml(...)}.
--%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="u" value="${sessionScope.utilisateur}"/>
<!doctype html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${titre}"/> — AssurFlow</title>
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css">
    <link rel="stylesheet" href="${ctx}/assets/css/app.css">
</head>
<body class="d-flex flex-column min-vh-100">
<nav class="navbar navbar-expand-xl navbar-dark bg-primary">
    <div class="container">
        <a class="navbar-brand fw-semibold" href="${ctx}/">AssurFlow</a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#menu-principal"
                aria-controls="menu-principal" aria-expanded="false" aria-label="Ouvrir le menu">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="menu-principal">
            <ul class="navbar-nav me-auto">
                <c:choose>
                    <c:when test="${u.role == 'CLIENT'}">
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/accueil">Accueil</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/contrats">Mes contrats</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/sinistres">Mes sinistres</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/paiements">Mes paiements</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/demandes">Mes demandes</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/assistant">Assistant</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/client/profil">Mon profil</a></li>
                    </c:when>
                    <c:when test="${u.role == 'AGENT'}">
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/accueil">Accueil</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/clients">Clients</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/contrats">Contrats</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/sinistres">Sinistres</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/paiements">Paiements</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/garanties">Garanties</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/statistiques">Statistiques</a></li>
                    </c:when>
                    <c:when test="${u.role == 'ADMIN'}">
                        <li class="nav-item"><a class="nav-link" href="${ctx}/admin/accueil">Accueil</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/admin/utilisateurs">Utilisateurs</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/admin/types-assurance">Types d'assurance</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/contrats">Contrats</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/agent/sinistres">Sinistres</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/admin/statistiques">Statistiques</a></li>
                    </c:when>
                    <c:otherwise>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/connexion">Connexion</a></li>
                        <li class="nav-item"><a class="nav-link" href="${ctx}/inscription">Inscription</a></li>
                    </c:otherwise>
                </c:choose>
            </ul>
            <c:if test="${not empty u}">
                <div class="d-flex align-items-center gap-3 ms-xl-3">
                    <span class="navbar-text text-white"><c:out value="${u.prenom} ${u.nom}"/></span>
                    <form method="post" action="${ctx}/deconnexion" class="m-0">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <button type="submit" class="btn btn-outline-light btn-sm">Déconnexion</button>
                    </form>
                </div>
            </c:if>
        </div>
    </div>
</nav>
<main class="container py-4 flex-grow-1">
<%@ include file="/WEB-INF/views/common/_flash.jsp" %>
