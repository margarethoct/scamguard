export const registrationsFixture = {
  objectClassName: "domain", ldhName: "EXAMPLE.ORG",
  events: [{ eventAction: "registration", eventDate: "2000-01-01T00:00:00Z" }],
  statuses: ["active"],
  entities: [{ roles: ["registrar"], vcardArray: ["vcard", [
    ["fn", {}, "text", "Example Registrar"], ["email", {}, "text", "fixture-contact@example.org"]
  ]] }]
};
