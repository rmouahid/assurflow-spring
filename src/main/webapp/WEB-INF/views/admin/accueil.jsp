<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Accueil administrateur"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%-- Page provisoire : remplacée par le tableau de bord de l'administrateur. --%>
<h1 class="h3">Bonjour <c:out value="${u.prenom}"/></h1>
<p class="text-muted mb-0">Rôle : <c:out value="${u.role}"/></p>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
