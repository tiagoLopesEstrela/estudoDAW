export class MessagesEvent{
    id: number;
    content: string;
    name: string;
    lobbieName: string;
    lobbieID: number;
    createdAt: string;

    constructor(data: any) {
        this.id = data.id;
        this.content = data.content;
        this.name = data.name;
        this.lobbieName = data.lobbieName;
        this.lobbieID = data.lobbieID;
        this.createdAt = data.createdAt;
    }
}