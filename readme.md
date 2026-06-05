# code coverage and reports plugins

* Check pom.xml on plugins section

# See HTML jacoco report

* /target/site/jacoco/index.html

# For Spring Boot 4+

* Check all new deps needed to add to be able to run tests

# Spring and maven profiles

* Spring default profile: props for MySQL DB
* Spring test profile: props for H2 DB
* Maven default profile:
    * run tests for H2 DB (application-test.properties)
    * tagged with @Tag("h2-test"),
    * execute mvn clean test or mvn clean test -Ddb=h2
* Maven default profile:
    * run tests for MySQL DB (application.properties)
    * tagged with @Tag("containers")
    * execute mvn clean test -Ddb=mysql