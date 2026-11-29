<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Types d'assurance"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Types d'assurance, administrateur (TypesAssuranceServlet).
    ${types} : tous les types, actifs ou non, triés par nom (TypeAssuranceLigne).
--%>
<fmt:setLocale value="fr_FR"/>
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Types d'assurance</h1>
    <a class="btn btn-primary" href="${ctx}/admin/types-assurance/nouveau">Nouveau type</a>
</div>

<c:choose>
    <c:when test="${empty types}">
        <p>Le catalogue ne contient aucun type d'assurance.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th scope="col">Nom</th>
                    <th scope="col" class="text-end">Prix de base</th>
                    <th scope="col" class="text-end">Garanties</th>
                    <th scope="col" class="text-end">Contrats</th>
                    <th scope="col">État</th>
                    <th scope="col" class="text-end">Actions</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="ligne" items="${types}">
                    <c:set var="t" value="${ligne.type}"/>
                    <tr>
                        <td><c:out value="${t.nom}"/> <code class="small"><c:out value="${t.code}"/></code></td>
                        <td class="text-end"><fmt:formatNumber value="${t.prixBase}" minFractionDigits="2"
                                                               maxFractionDigits="2"/> €</td>
                        <td class="text-end"><c:out value="${ligne.nombreGaranties}"/></td>
                        <td class="text-end"><c:out value="${ligne.nombreContrats}"/></td>
                        <td>
                            <c:choose>
                                <c:when test="${t.actif}"><span class="badge text-bg-success">Actif</span></c:when>
                                <c:otherwise><span class="badge text-bg-secondary">Désactivé</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td class="text-end">
                            <div class="d-flex justify-content-end gap-2">
                                <a class="btn btn-sm btn-outline-primary"
                                   href="${ctx}/admin/types-assurance/${t.id}/modifier">Modifier</a>
                                <c:choose>
                                    <c:when test="${t.actif}">
                                        <form method="post" action="${ctx}/admin/types-assurance/${t.id}/desactiver"
                                              class="m-0">
                                            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                                            <button type="submit" class="btn btn-sm btn-outline-danger">Désactiver</button>
                                        </form>
                                    </c:when>
                                    <c:otherwise>
                                        <form method="post" action="${ctx}/admin/types-assurance/${t.id}/reactiver"
                                              class="m-0">
                                            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                                            <button type="submit" class="btn btn-sm btn-outline-success">Réactiver</button>
                                        </form>
                                    </c:otherwise>
                                </c:choose>
                            </div>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
