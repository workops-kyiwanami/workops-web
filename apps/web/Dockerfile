# The build stage creates the Spring Boot jar inside Docker so the image does not depend on local target files.
FROM public.ecr.aws/amazoncorretto/amazoncorretto:25-al2023 AS build

WORKDIR /workspace

RUN dnf install -y unzip \
    && dnf clean all

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/

RUN chmod +x ./mvnw \
    && ./mvnw -B -DskipTests package

# The runtime stage keeps only the Corretto headless runtime and the built WorkOps web application jar.
FROM public.ecr.aws/amazoncorretto/amazoncorretto:25-al2023-headless

WORKDIR /app

COPY --from=build /workspace/target/workops-web-0.0.1-SNAPSHOT.jar /app/workops-web.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/workops-web.jar"]
