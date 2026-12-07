# The build stage creates the Spring Boot jar inside Docker so the image does not depend on local target files.
FROM public.ecr.aws/amazoncorretto/amazoncorretto:25-al2023 AS build

WORKDIR /workspace

RUN dnf install -y unzip \
    && dnf clean all

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY core/ core/
COPY asset/ asset/
COPY request/ request/
COPY app/ app/
COPY api/ api/

RUN chmod +x ./mvnw \
    && ./mvnw -B -DskipTests -pl app -am package

# The runtime stage keeps only the Corretto headless runtime and the built WorkOps web application jar.
FROM public.ecr.aws/amazoncorretto/amazoncorretto:25-al2023-headless

WORKDIR /app

COPY --from=build /workspace/app/target/workops-web.jar /app/workops-web.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/workops-web.jar"]
