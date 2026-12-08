# Used by Render (or any Docker host) to build and run MerchMatch online.
FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY src src
COPY web web
COPY data data
RUN javac -d out src/merchmatch/*.java
EXPOSE 8080
CMD ["java", "-cp", "out", "merchmatch.Main"]
