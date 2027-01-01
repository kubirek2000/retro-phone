FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY Relay.java .
RUN javac -d classes Relay.java
USER 1000
CMD ["java", "-Xmx256m", "-cp", "classes", "Relay"]
