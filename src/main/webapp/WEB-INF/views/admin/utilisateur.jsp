<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Compte utilisateur"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Fiche d'un compte côté admin (UtilisateursServlet, /admin/utilisateurs/{id}).
    ${utilisateur} : le compte ; ${estMoi} : vrai sur la fiche de l'admin connecté (pas de formulaire) ;
    ${roles} : AGENT et ADMIN ; ${formatDate} : format de la date de création.
--%>
<div class="mb-3">
    <a href="${ctx}/admin/utilisateurs">&larr; Retour à la liste</a>
</div>

<div class="d-flex align-items-center gap-3 mb-4">
    <h1 class="h3 mb-0"><c:out value="${utilisateur.prenom} ${utilisateur.nom}"/></h1>
    <c:choose>
        <c:when test="${utilisateur.actif}"><span class="badge text-bg-success">actif</span></c:when>
        <c:otherwise><span class="badge text-bg-secondary">désactivé</span></c:otherwise>
    </c:choose>
</div>

<div class="row g-4">
    <div class="col-lg-6">
        <div class="card card-body">
            <dl class="row mb-0">
                <dt class="col-sm-4">E-mail</dt>
                <dd class="col-sm-8"><c:out value="${utilisateur.email}"/></dd>
                <dt class="col-sm-4">Téléphone</dt>
                <dd class="col-sm-8">
                    <c:out value="${empty utilisateur.telephone ? '—' : utilisateur.telephone}"/>
                </dd>
                <dt class="col-sm-4">Rôle</dt>
                <dd class="col-sm-8">
                    <c:choose>
                        <c:when test="${utilisateur.role == 'ADMIN'}">Administrateur</c:when>
                        <c:when test="${utilisateur.role == 'AGENT'}">Agent</c:when>
                        <c:otherwise>Client</c:otherwise>
                    </c:choose>
                </dd>
                <dt class="col-sm-4">Créé le</dt>
                <dd class="col-sm-8">${utilisateur.dateCreation.format(formatDate)}</dd>
            </dl>
        </div>
    </div>

    <div class="col-lg-6">
        <c:choose>
            <c:when test="${estMoi}">
                <p class="text-body-secondary">
                    C'est votre compte : vous ne pouvez ni changer votre rôle ni le désactiver.
                </p>
            </c:when>
            <c:otherwise>
                <c:if test="${utilisateur.role != 'CLIENT'}">
                    <form method="post" action="${ctx}/admin/utilisateurs/${utilisateur.id}/role"
                          class="card card-body mb-3">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <label for="role" class="form-label">Changer le rôle</label>
                        <div class="d-flex gap-2">
                            <select id="role" name="role" class="form-select">
                                <c:forEach var="r" items="${roles}">
                                    <option value="${r}" ${utilisateur.role == r ? 'selected' : ''}>
                                        ${r == 'ADMIN' ? 'Administrateur' : 'Agent'}
                                    </option>
                                </c:forEach>
                            </select>
                            <button type="submit" class="btn btn-primary">Enregistrer</button>
                        </div>
                    </form>
                </c:if>

                <c:choose>
                    <c:when test="${utilisateur.actif}">
                        <form method="post" action="${ctx}/admin/utilisateurs/${utilisateur.id}/desactiver"
                              class="card card-body">
                            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                            <p class="mb-2">Un compte désactivé ne peut plus se connecter.</p>
                            <div><button type="submit" class="btn btn-outline-danger">Désactiver le compte</button></div>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <form method="post" action="${ctx}/admin/utilisateurs/${utilisateur.id}/activer"
                              class="card card-body">
                            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                            <p class="mb-2">Ce compte est désactivé.</p>
                            <div><button type="submit" class="btn btn-success">Réactiver le compte</button></div>
                        </form>
                    </c:otherwise>
                </c:choose>
            </c:otherwise>
        </c:choose>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
