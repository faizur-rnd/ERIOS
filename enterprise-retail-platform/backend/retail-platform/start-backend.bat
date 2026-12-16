@echo off
set "MAVEN_OPTS=-Djava.net.preferIPv4Stack=true -Dsun.nio.ch.disableUnixDomainSockets=true -Dorg.apache.tomcat.util.net.NioEndpoint.selectorPool.selectorProvider=sun.nio.ch.WindowsSelectorProvider -Djava.nio.channels.spi.SelectorProvider=sun.nio.ch.WindowsSelectorProvider"
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=dev