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
    && ./mvnw -B -DskipTests -pl api -am package

# The runtime stage keeps only the Corretto headless runtime and the built workops-api jar.
FROM public.ecr.aws/amazoncorretto/amazoncorretto:25-al2023-headless

WORKDIR /app

COPY --from=build /workspace/api/target/workops-api.jar /app/workops-api.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/workops-api.jar"]
