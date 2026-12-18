import { useState } from "react";

/**
 * Sidebar: the list of groups + the form for a new group + the members of the selected group.
 */
export default function Sidebar({
  me,
  groups,
  users,
  selectedGroup,
  selectedGroupId,
  onSelectGroup,
  onCreateGroup,
  onAddMember,
}) {
  const [newGroupName, setNewGroupName] = useState("");
  const [memberToAdd, setMemberToAdd] = useState("");

  const memberIds = selectedGroup ? selectedGroup.members.map((m) => m.id) : [];
  const notMembers = users.filter((u) => !memberIds.includes(u.id));

  function createGroup(event) {
    event.preventDefault();
    if (!newGroupName.trim()) return;
    onCreateGroup(newGroupName.trim());
    setNewGroupName("");
  }

  function addMember(event) {
    event.preventDefault();
    if (!memberToAdd) return;
    onAddMember(Number(memberToAdd));
    setMemberToAdd("");
  }

  return (
    <aside className="sidebar">
      <section className="card">
        <h2 className="section-title">Groups</h2>

        <ul className="group-list">
          {groups.map((group) => (
            <li key={group.id}>
              <button
                className={group.id === selectedGroupId ? "group-item active" : "group-item"}
                onClick={() => onSelectGroup(group.id)}
              >
                <span>{group.name}</span>
                <span className="pill">{group.members.length}</span>
              </button>
            </li>
          ))}
          {groups.length === 0 && <li className="muted small">Abhi koi group nahi</li>}
        </ul>

        <form className="inline-form" onSubmit={createGroup}>
          <input
            value={newGroupName}
            onChange={(e) => setNewGroupName(e.target.value)}
            placeholder="Naya group banaiye"
          />
          <button className="primary" type="submit">
            +
          </button>
        </form>
      </section>

      {selectedGroup && (
        <section className="card">
          <h2 className="section-title">Members</h2>

          <ul className="member-list">
            {selectedGroup.members.map((member) => (
              <li key={member.id}>
                <span className="avatar small-avatar">{member.name.charAt(0).toUpperCase()}</span>
                <span>{member.name}</span>
                {member.id === me.id && <span className="tag">aap</span>}
              </li>
            ))}
          </ul>

          {notMembers.length > 0 && (
            <form className="inline-form" onSubmit={addMember}>
              <select value={memberToAdd} onChange={(e) => setMemberToAdd(e.target.value)}>
                <option value="">Member add karo...</option>
                {notMembers.map((user) => (
                  <option key={user.id} value={user.id}>
                    {user.name}
                  </option>
                ))}
              </select>
              <button className="primary" type="submit">
                +
              </button>
            </form>
          )}
        </section>
      )}
    </aside>
  );
}
