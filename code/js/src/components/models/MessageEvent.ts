export class MessagesEvent{
    id: number;
    content: string;
    name: string;
    lobbyName: string;
    lobbyID: number;
    createdAt: string;

    constructor(data: any) {
        this.id = data.id;
        this.content = data.content;
        this.name = data.name;
        this.lobbyName = data.lobbyName;
        this.lobbyID = data.lobbyID;
        this.createdAt = data.createdAt;
    }
}